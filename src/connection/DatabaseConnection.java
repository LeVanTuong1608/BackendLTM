package connection;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnection {
	
    private Connection connection;

    public DatabaseConnection(){
        try {
            // MySQL JDBC URL
            // Assumptions: migrate from SQL Server to MySQL, keep database name the same (dbName)
            // Adjust user/password/host/port as needed on your machine
            String url = "jdbc:mysql://" + serverName + ":" + portNumber + "/" + dbName
                    + "?useUnicode=true&characterEncoding=utf-8&serverTimezone=UTC&useSSL=false&allowPublicKeyRetrieval=true";

            // Load MySQL driver
            Class.forName("com.mysql.cj.jdbc.Driver");
            this.connection = DriverManager.getConnection(url, userID, password);
        } catch (Exception ex){
            ex.printStackTrace();
        }
        
    }
    
    public Connection getConnection(){
        return this.connection;
    }
    
    
    // MySQL connection info (edit to match your local MySQL setup)
    private final String serverName = "localhost"; // MySQL host
    private final String dbName = "btlltm";        // Keep database name as requested
    private final String portNumber = "3306";      // MySQL default port
    // instance is not used for MySQL; kept for backward compatibility
    @Deprecated
    private final String instance = "";
    private final String userID = "root";         // Adjust if needed
    private final String password = "";           // Adjust if needed
    
    public void setConnection(Connection connection) {
        this.connection = connection;
    }
}
