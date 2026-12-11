package sqa;

import Model.*;
import java.lang.reflect.*;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;
import java.util.logging.Logger;

/** Runs production DAO code. The fixture supplies controlled JDBC responses without a database. */
public class IsolatedChecks {
    static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
    static <T> T proxy(Class<T> type, InvocationHandler handler) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class[]{type}, handler));
    }
    static class Accounts implements Driver {
        public boolean acceptsURL(String url) { return "jdbc:sqa:accounts".equals(url); }
        public Connection connect(String url, Properties props) {
            if (!acceptsURL(url)) return null;
            return proxy(Connection.class,(p,m,a)->{
                if (m.getName().equals("prepareStatement")) {
                    String query = a[0].toString().toLowerCase(Locale.ROOT);
                    require(query.contains("from users") && query.contains("username = ?") && query.contains("password = ?"),"Unexpected authentication query");
                    Map<Integer,String> args = new HashMap<>();
                    return proxy(PreparedStatement.class,(q,method,values)->{
                        switch (method.getName()) {
                            case "setString": args.put((Integer)values[0],(String)values[1]); return null;
                            case "executeQuery": return accountRows(args.get(1),args.get(2));
                            case "close": return null;
                            default: throw new UnsupportedOperationException(method.getName());
                        }
                    });
                }
                if (m.getName().equals("close")) return null;
                throw new UnsupportedOperationException(m.getName());
            });
        }
        ResultSet accountRows(String name, String pass) {
            Set<String> roles=Set.of("member","librarian","admin");
            boolean[] present={roles.contains(name) && "Demo!123".equals(pass)};
            return proxy(ResultSet.class,(p,m,a)->{
                switch(m.getName()){
                    case "next": boolean next=present[0];present[0]=false;return next;
                    case "getString": return a[0].equals("password") ? pass : name;
                    case "getInt": return 51;
                    case "close": return null;
                    default:throw new UnsupportedOperationException(m.getName());
                }
            });
        }
        public int getMajorVersion(){return 1;}
        public int getMinorVersion(){return 0;}
        public boolean jdbcCompliant(){return false;}
        public DriverPropertyInfo[] getPropertyInfo(String u,Properties p){return new DriverPropertyInfo[0];}
        public Logger getParentLogger(){return Logger.getGlobal();}
    }
    interface Check {void run() throws Exception;}
    static void validRoles(){
        for(String role:List.of("member","librarian","admin")){
            User u=AuthDAO.authenticateUser(role,"Demo!123");
            require(u!=null && u.getType()==User.UserType.fromString(role) && u.getUserId()==51,"Wrong role or user ID for "+role);
        }
    }
    static void rejectedInputs(){
        validRoles();
        for(String[] pair:new String[][]{{"admin","wrong"},{"","Demo!123"},{"member",""}})
            require(AuthDAO.authenticateUser(pair[0],pair[1])==null,"Invalid credentials accepted");
    }
    static void overdue(){
        LoanDAO dao=new LoanDAO(){@Override public void updateLoanStatus(Loan l){}};
        LocalDate today=LocalDate.now();
        for(LocalDate due:List.of(today,today.minusDays(1),today.minusYears(1))){
            Loan l=new Loan();l.setStatus(LoanStatus.PENDING);l.setDueDate(due);dao.checkDueDate(l);
            LoanStatus expected=due.isBefore(today)?LoanStatus.OVERDUE:LoanStatus.PENDING;
            require(l.getStatus()==expected,"due="+due+", run="+today+", expected="+expected+", observed="+l.getStatus());
        }
    }
    public static void main(String[] args)throws Exception{
        DriverManager.registerDriver(new Accounts());
        Map<String,Check> cases=new LinkedHashMap<>();cases.put("BC-01",IsolatedChecks::validRoles);cases.put("BC-02",IsolatedChecks::rejectedInputs);cases.put("GD-02",IsolatedChecks::overdue);
        int failures=0;
        for(var test:cases.entrySet())try{test.getValue().run();System.out.println(test.getKey()+" PASS");}
        catch(AssertionError e){failures++;System.out.println(test.getKey()+" FAIL "+e.getMessage());}
        if(failures>0)System.exit(1);
    }
}
