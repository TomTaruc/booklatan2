package sqa;
import java.nio.file.*;
import java.sql.*;
import java.util.*;
import io.github.cdimascio.dotenv.Dotenv;
class Fixture {
    static Connection connection()throws SQLException{
        Dotenv e=Dotenv.load(); String url=e.get("DB_URL");
        if(url==null || !url.matches("jdbc:mysql://(localhost|127\\.0\\.0\\.1)(:[0-9]+)?/booklatan_sqa"))
            throw new IllegalStateException("Use a local booklatan_sqa fixture database");
        return DriverManager.getConnection(url,e.get("DB_USER"),e.get("DB_PASSWORD"));
    }
    static String value(String sql)throws Exception{
        try(Connection c=connection(); Statement s=c.createStatement(); ResultSet r=s.executeQuery(sql)){
            if(!r.next()) throw new AssertionError("No result: "+sql);
            return r.getString(1);
        }
    }
    static void exec(String sql)throws Exception{
        try(Connection c=connection();Statement s=c.createStatement()){s.execute(sql);}
    }
    static void reset()throws Exception{
        if(!"1".equals(value("select version from sqa_fixture")))throw new IllegalStateException("Fixture marker missing");
        if("0".equals(value("select @@lower_case_table_names")))throw new IllegalStateException("Fixture needs case-insensitive table names");
        try(Connection c=connection();Statement s=c.createStatement()){
            c.setAutoCommit(false);
            for(String table:List.of("reservationbook","loanbook","fine","reservation","loan","bookauthor","book","member","staff","users","author","publisher","library"))
                s.executeUpdate("delete from "+table);
            for(String query:Files.readString(Path.of("fixture/seed.sql")).split(";"))
                if(!query.isBlank())s.executeUpdate(query);
            c.commit();
        }
    }
}
