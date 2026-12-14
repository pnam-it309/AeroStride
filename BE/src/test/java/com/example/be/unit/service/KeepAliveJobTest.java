package com.example.be.unit.service;

import com.example.be.core.common.controller.CronController;
import com.example.be.core.common.dto.ApiResponse;
import com.example.be.infrastructure.jobs.KeepAliveJob;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class KeepAliveJobTest {

    @Mock
    private JdbcTemplate jdbcTemplate;

    @InjectMocks
    private KeepAliveJob keepAliveJob;

    @Test
    void pingDatabase_returnsUpWhenSelectOneSucceeds() {
        when(jdbcTemplate.queryForObject("SELECT 1", Integer.class)).thenReturn(1);

        KeepAliveJob.DbPingResult result = keepAliveJob.pingDatabase();

        assertTrue(result.up());
        assertNull(result.error());
        assertNotNull(result.checkedAt());
        verify(jdbcTemplate, times(1)).queryForObject("SELECT 1", Integer.class);
    }

    @Test
    void pingDatabase_returnsDownGracefullyWhenDatabaseFails() {
        when(jdbcTemplate.queryForObject("SELECT 1", Integer.class))
                .thenThrow(new DataAccessResourceFailureException("Connection refused"));

        KeepAliveJob.DbPingResult result = keepAliveJob.pingDatabase();

        assertFalse(result.up());
        assertNotNull(result.error());
        assertTrue(result.error().contains("Connection refused"));
    }

    @Test
    void cronControllerPingDb_returns200WhenUpAnd503WhenDown() {
        CronController controller = new CronController(keepAliveJob);

        when(jdbcTemplate.queryForObject("SELECT 1", Integer.class)).thenReturn(1);
        ResponseEntity<ApiResponse<Map<String, Object>>> okResponse = controller.pingDbGet();
        assertEquals(HttpStatus.OK, okResponse.getStatusCode());
        assertNotNull(okResponse.getBody());
        assertEquals("UP", okResponse.getBody().getData().get("dbStatus"));

        when(jdbcTemplate.queryForObject("SELECT 1", Integer.class))
                .thenThrow(new DataAccessResourceFailureException("Aiven paused"));
        ResponseEntity<ApiResponse<Map<String, Object>>> downResponse = controller.pingDbGet();
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, downResponse.getStatusCode());
        assertNotNull(downResponse.getBody());
        assertEquals("DOWN", downResponse.getBody().getData().get("dbStatus"));
        assertFalse(downResponse.getBody().getData().containsKey("error"));

        ResponseEntity<ApiResponse<Map<String, Object>>> pingDown = controller.pingGet();
        assertNotNull(pingDown.getBody());
        assertEquals("DOWN", pingDown.getBody().getData().get("dbStatus"));
        assertFalse(pingDown.getBody().getData().containsKey("dbError"));
    }
}
