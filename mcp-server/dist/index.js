"use strict";
var __importDefault = (this && this.__importDefault) || function (mod) {
    return (mod && mod.__esModule) ? mod : { "default": mod };
};
Object.defineProperty(exports, "__esModule", { value: true });
const node_crypto_1 = __importDefault(require("node:crypto"));
const express_1 = __importDefault(require("express"));
const cors_1 = __importDefault(require("cors"));
const mcp_js_1 = require("@modelcontextprotocol/sdk/server/mcp.js");
const sse_js_1 = require("@modelcontextprotocol/sdk/server/sse.js");
const dotenv_1 = __importDefault(require("dotenv"));
const policies_1 = require("./tools/policies");
const products_1 = require("./tools/products");
const orders_1 = require("./tools/orders");
const vouchers_1 = require("./tools/vouchers");
dotenv_1.default.config();
const app = (0, express_1.default)();
app.disable('x-powered-by');
const PORT = Number.parseInt(process.env.PORT || '3000', 10);
const MCP_API_KEY = process.env.MCP_API_KEY?.trim() || '';
const IS_PRODUCTION = process.env.NODE_ENV === 'production';
const MAX_SESSIONS = Number.parseInt(process.env.MCP_MAX_SESSIONS || '100', 10);
const allowedOrigins = new Set((process.env.ALLOWED_ORIGINS
    ? process.env.ALLOWED_ORIGINS.split(',').map((o) => o.trim())
    : ['http://localhost:5173', 'http://localhost:3000', 'https://aerostride.me']).filter((origin) => Boolean(origin) && origin !== '*'));
app.use((0, cors_1.default)({
    origin: (origin, callback) => {
        if (!origin || allowedOrigins.has(origin)) {
            callback(null, true);
        }
        else {
            callback(new Error('CORS policy: origin not allowed'));
        }
    },
    credentials: true
}));
app.use(express_1.default.json({ limit: '1mb' }));
function verifyApiKey(req, res, next) {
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
    const valid = expectedBuf.length === providedBuf.length && node_crypto_1.default.timingSafeEqual(expectedBuf, providedBuf);
    if (!valid) {
        res.status(401).json({ error: 'Unauthorized MCP client' });
        return;
    }
    next();
}
function createMcpServer() {
    console.info("Initializing AeroStride MCP Server...");
    const server = new mcp_js_1.McpServer({
        name: "AeroStride MCP Server",
        version: "2.0.0"
    });
    server.tool(policies_1.policiesTool.name, policies_1.policiesTool.description, policies_1.policiesTool.parameters, policies_1.policiesTool.handler);
    server.tool(products_1.searchProductsTool.name, products_1.searchProductsTool.description, products_1.searchProductsTool.parameters, products_1.searchProductsTool.handler);
    server.tool(products_1.checkVariantStockTool.name, products_1.checkVariantStockTool.description, products_1.checkVariantStockTool.parameters, products_1.checkVariantStockTool.handler);
    server.tool(orders_1.trackOrderTool.name, orders_1.trackOrderTool.description, orders_1.trackOrderTool.parameters, orders_1.trackOrderTool.handler);
    server.tool(vouchers_1.getActiveVouchersTool.name, vouchers_1.getActiveVouchersTool.description, vouchers_1.getActiveVouchersTool.parameters, vouchers_1.getActiveVouchersTool.handler);
    return server;
}
const sessions = new Map();
app.get("/health", (_req, res) => {
    res.json({ status: "UP", activeSessions: sessions.size });
});
app.get(["/sse", "/sse/sse"], verifyApiKey, async (_req, res) => {
    if (sessions.size >= MAX_SESSIONS) {
        res.status(429).json({ error: 'Maximum concurrent MCP sessions reached' });
        return;
    }
    console.info("New SSE connection established");
    const server = createMcpServer();
    const absoluteEndpoint = process.env.MCP_MESSAGE_ENDPOINT || "/message";
    const transport = new sse_js_1.SSEServerTransport(absoluteEndpoint, res);
    const sessionId = transport.sessionId;
    sessions.set(sessionId, { server, transport });
    res.on("close", () => {
        sessions.delete(sessionId);
        server.close().catch((err) => {
            console.error(`Error closing MCP session ${sessionId}:`, err);
        });
    });
    await server.connect(transport);
    res.write(": " + "x".repeat(2048) + "\n\n");
});
app.post(["/message", "/sse/message"], verifyApiKey, async (req, res) => {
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
    }
    catch (error) {
        console.error(`Error handling MCP message for session ${sessionId}:`, error);
        if (!res.headersSent) {
            res.status(500).json({ error: "Failed to process MCP message" });
        }
    }
});
app.listen(PORT, () => {
    console.info(`AeroStride MCP Server is running on port ${PORT}`);
});
