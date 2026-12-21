package com.staymate.dao;

import java.sql.*;
import java.util.*;
import java.math.BigDecimal;

/** Each instance belongs to one request and uses its transaction connection. */
public final class StayDao {
    private final Connection c;
    public StayDao(Connection c) { this.c=c; }

    public static final class Row extends LinkedHashMap<String,Object> {
        private static final long serialVersionUID=1L;
        public long id(String name) { return ((Number)get(name)).longValue(); }
        public String str(String name) { return Objects.toString(get(name),""); }
        public BigDecimal money(String name) { return (BigDecimal)get(name); }
    }

    private void bind(PreparedStatement s,Object[] params) throws SQLException {
        for(int i=0;i<params.length;i++) s.setObject(i+1,params[i]);
    }

    public List<Row> list(String sql,Object... args) throws SQLException {
        try(var s=c.prepareStatement(sql)) {
            bind(s,args);
            try(var rs=s.executeQuery()) {
                var rows=new ArrayList<Row>();
                var meta=rs.getMetaData();
                while(rs.next()) {
                    var row=new Row();
                    for(int i=1;i<=meta.getColumnCount();i++) row.put(meta.getColumnLabel(i),rs.getObject(i));
                    rows.add(row);
                }
                return rows;
            }
        }
    }
    /** Use Connector/J streaming mode for large read-only CSV exports. */
    public void stream(String query,java.util.function.Consumer<Row> consume,Object... args) throws SQLException {
        try(var statement=c.prepareStatement(query,ResultSet.TYPE_FORWARD_ONLY,ResultSet.CONCUR_READ_ONLY)){
            statement.setFetchSize(Integer.MIN_VALUE);
            bind(statement,args);
            try(var rs=statement.executeQuery()){
                var meta=rs.getMetaData();
                while(rs.next()){
                    Row row=new Row();
                    for(int i=1;i<=meta.getColumnCount();i++)row.put(meta.getColumnLabel(i),rs.getObject(i));
                    consume.accept(row);
                }
            }
        }
    }

    public Row first(String sql,Object... args) throws SQLException {
        var rows=list(sql,args);
        return rows.isEmpty()?null:rows.get(0);
    }
    public Row require(String sql,Object... args) throws SQLException {
        Row row=first(sql,args);
        if(row==null) throw new IllegalArgumentException("This item is no longer available. Refresh and try again.");
        return row;
    }
    public int change(String sql,Object... args) throws SQLException {
        try(var s=c.prepareStatement(sql)) { bind(s,args); return s.executeUpdate(); }
    }
    public long add(String sql,Object... args) throws SQLException {
        try(var s=c.prepareStatement(sql,Statement.RETURN_GENERATED_KEYS)) {
            bind(s,args);
            s.executeUpdate();
            try(var keys=s.getGeneratedKeys()) {
                if(!keys.next()) throw new SQLException("Missing record ID");
                return keys.getLong(1);
            }
        }
    }
    public long count(String sql,Object... args) throws SQLException { return require(sql,args).id("n"); }
    public void notifyUser(long uid,String type,String message,long item) throws SQLException {
        change("INSERT INTO notifications(user_id,notification_type,title,message,related_record_id) VALUES(?,?,?,?,?)",
            uid,type,"StayMate update",message,item);
    }
}
