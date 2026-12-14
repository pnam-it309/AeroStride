import crypto from 'node:crypto';
import express from 'express';
import type { NextFunction, Request, Response } from 'express';
import cors from 'cors';
import { McpServer } from "@modelcontextprotocol/sdk/server/mcp.js";
import { SSEServerTransport } from "@modelcontextprotocol/sdk/server/sse.js";
import dotenv from 'dotenv';
import { policiesTool } from './tools/policies';
import { checkVariantStockTool, searchProductsTool } from './tools/products';
import { trackOrderTool } from './tools/orders';
import { getActiveVouchersTool } from './tools/vouchers';

dotenv.config();

const app = express();
app.disable('x-powered-by');
const PORT = Number.parseInt(process.env.PORT || '3000', 10);
const MCP_API_KEY = process.env.MCP_API_KEY?.trim() || '';
const IS_PRODUCTION = process.env.NODE_ENV === 'production';
const MAX_SESSIONS = Number.parseInt(process.env.MCP_MAX_SESSIONS || '100', 10);

const allowedOrigins: Set<string> = new Set(
    (process.env.ALLOWED_ORIGINS
        ? process.env.ALLOWED_ORIGINS.split(',').map((o: string) => o.trim())
        : ['http://localhost:5173', 'http://localhost:3000', 'https://aerostride.me']
    ).filter((origin: string) => Boolean(origin) && origin !== '*')
);

app.use(cors({
    origin: (origin: string | undefined, callback: (err: Error | null, allow?: boolean) => void) => {
        if (!origin || allowedOrigins.has(origin)) {
            callback(null, true);
        } else {
            callback(new Error('CORS policy: origin not allowed'));
        }
    },
    credentials: true
}));

app.use(express.json({ limit: '1mb' }));

function verifyApiKey(req: Request, res: Response, next: NextFunction) {
    if (!MCP_API_KEY) {
        if (IS_PRODUCTION) {
            res.status(503).json({ error: 'MCP_API_KEY must be configured in production' });
            return;
        }
        next();
        return;
    }

    const authHeader = req.header('authorization') || '';
    const bearerToken = authHeader.startsWith('Bearer ') ? authHeader.slice(7).trim() : '';
    const apiKeyHeader = (req.header('x-api-key') || '').trim();
    const provided = bearerToken || apiKeyHeader;

    const expectedBuf = Buffer.from(MCP_API_KEY, 'utf8');
    const providedBuf = Buffer.from(provided, 'utf8');
    const valid = expectedBuf.length === providedBuf.length && crypto.timingSafeEqual(expectedBuf, providedBuf);

    if (!valid) {
        res.status(401).json({ error: 'Unauthorized MCP client' });
        return;
    }
    next();
}

function createMcpServer() {
    console.info("Initializing AeroStride MCP Server...");
    const server = new McpServer({
        name: "AeroStride MCP Server",
        version: "2.0.0"
    });

    server.tool(
        policiesTool.name,
        policiesTool.description,
        policiesTool.parameters,
        policiesTool.handler
    );

    server.tool(
        searchProductsTool.name,
        searchProductsTool.description,
        searchProductsTool.parameters,
        searchProductsTool.handler
    );

    server.tool(
        checkVariantStockTool.name,
        checkVariantStockTool.description,
        checkVariantStockTool.parameters,
        checkVariantStockTool.handler
    );

    server.tool(
        trackOrderTool.name,
        trackOrderTool.description,
        trackOrderTool.parameters,
        trackOrderTool.handler
    );

    server.tool(
        getActiveVouchersTool.name,
        getActiveVouchersTool.description,
        getActiveVouchersTool.parameters,
        getActiveVouchersTool.handler
    );

    return server;
}

interface McpSession {
    server: McpServer;
    transport: SSEServerTransport;
}

const sessions = new Map<string, McpSession>();

app.get("/health", (_req: Request, res: Response) => {
    res.json({ status: "UP", activeSessions: sessions.size });
});

app.get(["/sse", "/sse/sse"], verifyApiKey, async (_req: Request, res: Response) => {
    if (sessions.size >= MAX_SESSIONS) {
        res.status(429).json({ error: 'Maximum concurrent MCP sessions reached' });
        return;
    }
    console.info("New SSE connection established");
    const server = createMcpServer();
    const absoluteEndpoint = process.env.MCP_MESSAGE_ENDPOINT || "/message";
    const transport = new SSEServerTransport(absoluteEndpoint, res);
    const sessionId = transport.sessionId;

    sessions.set(sessionId, { server, transport });

    res.on("close", () => {
        sessions.delete(sessionId);
        server.close().catch((err: unknown) => {
            console.error(`Error closing MCP session ${sessionId}:`, err);
        });
    });

    await server.connect(transport);
    res.write(": " + "x".repeat(2048) + "\n\n");
});

app.post(["/message", "/sse/message"], verifyApiKey, async (req: Request, res: Response) => {
    const rawSessionId = req.query.sessionId;
    const sessionId = typeof rawSessionId === "string" ? rawSessionId.trim() : "";

    if (!sessionId) {
        res.status(400).json({ error: "Missing sessionId query parameter" });
        return;
    }

    const session = sessions.get(sessionId);
    if (!session) {
        res.status(404).json({ error: "SSE session not found or closed" });
        return;
    }

    try {
        await session.transport.handlePostMessage(req, res, req.body);
    } catch (error: unknown) {
        console.error(`Error handling MCP message for session ${sessionId}:`, error);
        if (!res.headersSent) {
            res.status(500).json({ error: "Failed to process MCP message" });
        }
    }
});

app.listen(PORT, () => {
    console.info(`AeroStride MCP Server is running on port ${PORT}`);
});
