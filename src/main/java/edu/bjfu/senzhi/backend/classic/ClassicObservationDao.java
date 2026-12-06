package edu.bjfu.senzhi.backend.classic;

import java.io.InputStream;
import java.io.IOException;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/** 独立 JDBC 示例：不经过 MyBatis，也不写入其他成员的业务表。 */
public class ClassicObservationDao {
    private Connection connect() throws SQLException {
        Properties p = new Properties();
        try (InputStream in = getClass().getClassLoader().getResourceAsStream("db.properties")) {
            if (in == null) throw new IOException("Missing db.properties");
            p.load(in);
            Class.forName(p.getProperty("jdbc.driver"));
        } catch (IOException | ClassNotFoundException e) {
            throw new SQLException("Database configuration unavailable", e);
        }
        return DriverManager.getConnection(p.getProperty("jdbc.url"), p.getProperty("jdbc.username"), p.getProperty("jdbc.password"));
    }
    public long count(long userId, String keyword) throws SQLException {
        String sql = "SELECT COUNT(*) FROM classic_observation_demo WHERE user_id=? AND is_deleted=0 AND (LOCATE(?,species_name)>0 OR LOCATE(?,note)>0)";
        try (Connection c=connect(); PreparedStatement ps=c.prepareStatement(sql)) {
            ps.setLong(1,userId); ps.setString(2,keyword); ps.setString(3,keyword);
            try (ResultSet rs=ps.executeQuery()) { rs.next(); return rs.getLong(1); }
        }
    }
    public List<ClassicObservation> list(long userId, String keyword, int size, long offset) throws SQLException {
        String sql="SELECT id,species_name,note FROM classic_observation_demo WHERE user_id=? AND is_deleted=0 AND (LOCATE(?,species_name)>0 OR LOCATE(?,note)>0) ORDER BY id DESC LIMIT ? OFFSET ?";
        List<ClassicObservation> rows=new ArrayList<>();
        // try-with-resources 在异常时也会关闭连接、语句、结果集。
        try (Connection c=connect(); PreparedStatement ps=c.prepareStatement(sql)) {
            ps.setLong(1,userId); ps.setString(2,keyword); ps.setString(3,keyword); ps.setInt(4,size); ps.setLong(5,offset);
            try (ResultSet rs=ps.executeQuery()) {
                while(rs.next()) rows.add(new ClassicObservation(rs.getLong("id"),rs.getString("species_name"),rs.getString("note")));
            }
        }
        return rows;
    }
    public ClassicObservation find(long userId,long id) throws SQLException {
        try(Connection c=connect(); PreparedStatement ps=c.prepareStatement("SELECT id,species_name,note FROM classic_observation_demo WHERE id=? AND user_id=? AND is_deleted=0")) {
            ps.setLong(1,id); ps.setLong(2,userId);
            try(ResultSet rs=ps.executeQuery()) { return rs.next()?new ClassicObservation(rs.getLong(1),rs.getString(2),rs.getString(3)):null; }
        }
    }
    public boolean save(long userId,ClassicObservation bean) throws SQLException {
        boolean insert=bean.getId()==0;
        String sql=insert?"INSERT INTO classic_observation_demo(species_name,note,user_id) VALUES(?,?,?)":"UPDATE classic_observation_demo SET species_name=?,note=? WHERE user_id=? AND id=? AND is_deleted=0";
        try(Connection c=connect(); PreparedStatement ps=c.prepareStatement(sql)) {
            ps.setString(1,bean.getSpeciesName()); ps.setString(2,bean.getNote()); ps.setLong(3,userId);
            if(!insert) ps.setLong(4,bean.getId());
            return ps.executeUpdate()==1;
        }
    }
    public boolean archive(long userId,long id) throws SQLException {
        try(Connection c=connect(); PreparedStatement ps=c.prepareStatement("UPDATE classic_observation_demo SET is_deleted=1 WHERE id=? AND user_id=? AND is_deleted=0")) {
            ps.setLong(1,id); ps.setLong(2,userId); return ps.executeUpdate()==1;
        }
    }
}
