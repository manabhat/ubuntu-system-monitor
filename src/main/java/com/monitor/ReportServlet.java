
package com.monitor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.regex.Pattern;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet(urlPatterns = {"/api/reports", "/reports/*"})
public class ReportServlet extends HttpServlet {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private Path reportDirectory;

    @Override
    public void init() throws ServletException {

        String tomcatBase = System.getProperty("catalina.base");

        if (tomcatBase == null || tomcatBase.isBlank()) {
            tomcatBase = System.getProperty("user.home");
        }

        reportDirectory = Path.of(tomcatBase, "reports");

        try {
            Files.createDirectories(reportDirectory);
        } catch (IOException e) {
            throw new ServletException(
                    "Unable to create reports directory.", e
            );
        }
    }

    @Override
    protected void doPost(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        try {

            String requestBody = request.getReader()
                    .lines()
                    .reduce("", String::concat);

            JsonObject input = JsonParser.parseString(requestBody)
                    .getAsJsonObject();

            if (!input.has("email") || !input.has("metrics")
                    || input.get("email").isJsonNull()
                    || !input.get("metrics").isJsonObject()) {

                sendError(response, 400,
                        "Email or system metrics are missing.");
                return;
            }

            String email = input.get("email").getAsString().trim();

            if (!EMAIL_PATTERN.matcher(email).matches()) {
                sendError(response, 400, "Invalid email address.");
                return;
            }

            JsonObject metrics = input.getAsJsonObject("metrics");

            if (metrics.isEmpty()) {
                sendError(response, 400, "No system metrics available.");
                return;
            }

            String reportId = UUID.randomUUID().toString();

            String html = generateReport(metrics, reportId);

            Path reportFile =
                    reportDirectory.resolve(reportId + ".html");

            Files.writeString(
                    reportFile,
                    html,
                    StandardCharsets.UTF_8
            );

            String reportUrl = createReportUrl(request, reportId);

            GmailReportSender.sendReport(email, reportUrl);

            JsonObject result = new JsonObject();

            result.addProperty(
                    "message",
                    "Report generated and email sent successfully."
            );

            result.addProperty("reportUrl", reportUrl);

            response.setStatus(HttpServletResponse.SC_OK);
            response.getWriter().write(result.toString());

        } catch (Exception e) {

            getServletContext().log(
                    "Report generation or email sending failed.", e
            );

            sendError(
                    response,
                    500,
                    "Unable to generate or email report. Check Tomcat logs."
            );
        }
    }

    @Override
    protected void doGet(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws ServletException, IOException {

        String pathInfo = request.getPathInfo();

        if (pathInfo == null ||
                !pathInfo.matches("/[a-f0-9-]{36}")) {

            response.sendError(404, "Report not found.");
            return;
        }

        String reportId = pathInfo.substring(1);

        Path reportFile =
                reportDirectory.resolve(reportId + ".html");

        if (!Files.isRegularFile(reportFile)) {
            response.sendError(404, "Report not found.");
            return;
        }

        response.setContentType("text/html");
        response.setCharacterEncoding("UTF-8");

        response.setHeader("Cache-Control", "no-store");
        response.setHeader("X-Content-Type-Options", "nosniff");

        Files.copy(reportFile, response.getOutputStream());
    }

    private String createReportUrl(
            HttpServletRequest request,
            String reportId
    ) {

        String publicBaseUrl =
                System.getenv("MONITOR_PUBLIC_BASE_URL");

        if (publicBaseUrl != null && !publicBaseUrl.isBlank()) {

            publicBaseUrl = publicBaseUrl.replaceAll("/+$", "");

            return publicBaseUrl
                    + request.getContextPath()
                    + "/reports/" + reportId;
        }

        return request.getScheme() + "://"
                + request.getServerName() + ":"
                + request.getServerPort()
                + request.getContextPath()
                + "/reports/" + reportId;
    }

    private String generateReport(
            JsonObject metrics,
            String reportId
    ) {

        StringBuilder rows = new StringBuilder();

        for (String key : metrics.keySet()) {

            String value = metrics.get(key).isJsonNull()
                    ? "N/A"
                    : metrics.get(key).getAsString();

            rows.append("<tr><th>")
                    .append(escape(key))
                    .append("</th><td>")
                    .append(escape(value))
                    .append("</td></tr>");
        }

        return """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport"
                          content="width=device-width, initial-scale=1.0">

                    <title>Ubuntu System Monitor Report</title>

                    <style>
                        * {
                            box-sizing: border-box;
                        }

                        body {
                            font-family: Arial, sans-serif;
                            background: #f1f5f9;
                            color: #172033;
                            padding: 30px;
                        }

                        main {
                            max-width: 850px;
                            margin: auto;
                            background: white;
                            padding: 35px;
                            border-radius: 14px;
                            box-shadow: 0 5px 25px #00000012;
                        }

                        h1 {
                            color: #2563eb;
                        }

                        table {
                            width: 100%;
                            border-collapse: collapse;
                            margin-top: 25px;
                        }

                        th, td {
                            padding: 14px;
                            border-bottom: 1px solid #e2e8f0;
                            text-align: left;
                            overflow-wrap: anywhere;
                        }

                        th {
                            width: 40%;
                            color: #475569;
                        }

                        .footer {
                            margin-top: 30px;
                            color: #64748b;
                            font-size: 13px;
                        }
                    </style>
                </head>

                <body>
                    <main>
                        <h1>Ubuntu System Monitor</h1>
                        <h2>System Health Report</h2>

                        <p>
                            <strong>Report ID:</strong> REPORT_ID
                        </p>

                        <p>
                            <strong>Generated:</strong> GENERATED_AT
                        </p>

                        <table>
                            <tbody>
                                REPORT_ROWS
                            </tbody>
                        </table>

                        <p class="footer">
                            Generated by Ubuntu System Monitor.
                        </p>
                    </main>
                </body>
                </html>
                """
                .replace("REPORT_ID", escape(reportId))
                .replace(
                        "GENERATED_AT",
                        escape(LocalDateTime.now().toString())
                )
                .replace("REPORT_ROWS", rows.toString());
    }

    private String escape(String value) {

        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    private void sendError(
            HttpServletResponse response,
            int status,
            String message
    ) throws IOException {

        response.setStatus(status);

        JsonObject error = new JsonObject();
        error.addProperty("error", message);

        response.getWriter().write(error.toString());
    }
}
