package com.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;

import java.io.File;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;

@WebServlet("/upload")
@MultipartConfig
public class FileUploadServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        // Storage path from web.xml
        String uploadPath = getServletContext().getInitParameter("storageLocation");
        File uploadDir = new File(uploadPath);
        if (!uploadDir.exists()) uploadDir.mkdirs();

        // DB config from web.xml
        String dbURL = getServletContext().getInitParameter("dbURL");
        String dbUser = getServletContext().getInitParameter("dbUser");
        String dbPassword = getServletContext().getInitParameter("dbPassword");

        try {
            //  Load MySQL Driver (important for Tomcat)
            Class.forName("com.mysql.cj.jdbc.Driver");

            try (Connection conn = DriverManager.getConnection(dbURL, dbUser, dbPassword)) {

                for (Part part : request.getParts()) {
                    String fileName = part.getSubmittedFileName();

                    if (fileName != null && !fileName.isEmpty()) {
                        if (isAllowedFile(fileName)) {
                            String filePath = uploadPath + File.separator + fileName;
                            part.write(filePath);

                            //  Insert file details into DB
                            String sql = "INSERT INTO uploaded_files (file_name, file_path, file_type) VALUES (?, ?, ?)";
                            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                                ps.setString(1, fileName);
                                ps.setString(2, filePath);
                                ps.setString(3, getFileType(fileName));
                                ps.executeUpdate();
                            }
                        } else {
                            response.setContentType("text/html");
                            response.getWriter().println("<h3 style='color:red;'>Only PDF and Excel files are allowed!</h3>");
                            return;
                        }
                    }
                }

                response.setContentType("text/html");
                response.getWriter().println("<h2>Upload successful & stored in DB!</h2>");

            }
        } catch (Exception e) {
            e.printStackTrace();
            response.setContentType("text/html");
            response.getWriter().println("<h3 style='color:red;'>Error: " + e.getMessage() + "</h3>");
        }
    }

    // Validate file type
    private boolean isAllowedFile(String fileName) {
        String lowerCaseName = fileName.toLowerCase();
        return lowerCaseName.endsWith(".pdf") ||
                lowerCaseName.endsWith(".xls") ||
                lowerCaseName.endsWith(".xlsx");
    }

    //  Return file type for DB
    private String getFileType(String fileName) {
        if (fileName.toLowerCase().endsWith(".pdf")) return "PDF";
        if (fileName.toLowerCase().endsWith(".xls") || fileName.toLowerCase().endsWith(".xlsx")) return "Excel";
        return "Unknown";
    }
}
