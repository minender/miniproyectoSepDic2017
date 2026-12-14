import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;




public class TestDB {
	public static void main(String[] args) throws InstantiationException, IllegalAccessException, ClassNotFoundException, SQLException
	{
		try
		{
		String url = "jdbc:postgresql://127.0.0.1:5432/namedb";
		String user = "userdb";
		String password = "password";

		// Load the Connector/J driver
		Class.forName("org.postgresql.Driver").newInstance();
		// Establish connection to MySQL
		Connection conn = DriverManager.getConnection(url, user, password);
                System.out.println("Everything OK");
		}
		catch(Exception e)
		{
			e.printStackTrace();
		}

	}
}
