
package com.monitor;

import java.io.IOException;
import java.util.Map;

import com.google.gson.Gson;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/api/system-info")
public class SystemMonitorServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final Gson gson = new Gson();

    private SystemMonitorService monitorService;

    @Override
    public void init() throws ServletException {

        monitorService = new SystemMonitorService();

        System.out.println("System Monitor Servlet initialized.");
    }

    @Override
    protected void doGet(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        // Set response format
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        // Prevent browser caching
        response.setHeader("Cache-Control", "no-store");

        try {

            // Collect system information
            Map<String, Object> systemInfo =
                    monitorService.getSystemInfo();

            // Convert Java Map into JSON
            String jsonResponse = gson.toJson(systemInfo);

            // Set HTTP response status
            if ("Error".equals(systemInfo.get("status"))) {

                response.setStatus(
                        HttpServletResponse.SC_INTERNAL_SERVER_ERROR);

            } else {

                response.setStatus(
                        HttpServletResponse.SC_OK);
            }

            // Send JSON response
            response.getWriter().write(jsonResponse);

        } catch (Exception e) {

            response.setStatus(
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR);

            response.getWriter().write(
                    gson.toJson(Map.of(
                            "status", "Error",
                            "message", "Unable to retrieve system information"
                    ))
            );

            e.printStackTrace();
        }
    }

    @Override
    public void destroy() {

        System.out.println("System Monitor Servlet destroyed.");
    }
}
