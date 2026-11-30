package com.thapar.tasks.dao;

import com.thapar.tasks.exception.DataAccessException;
import com.thapar.tasks.util.AppLogger;
import com.thapar.tasks.util.DBUtil;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * Abstract base class with the code every DAO shares.
 * Each subclass only has to say how one ResultSet row becomes an object (mapRow).
 */
public abstract class BaseDAO<T> implements Dao<T> {

    protected static final Logger LOG = AppLogger.get();

    protected Connection connect() throws SQLException {
        return DBUtil.getConnection();
    }

    /** Turn the current row of the ResultSet into one object. */
    protected abstract T mapRow(ResultSet rs) throws SQLException;

    protected List<T> mapAll(ResultSet rs) throws SQLException {
        List<T> list = new ArrayList<>();
        while (rs.next()) {
            list.add(mapRow(rs));
        }
        return list;
    }

    protected DataAccessException fail(String action, SQLException e) {
        LOG.severe(action + " failed: " + e.getMessage());
        return new DataAccessException("Database error while trying to " + action + ".", e);
    }

    protected void rollback(Connection con) {
        if (con == null) return;
        try {
            con.rollback();
        } catch (SQLException e) {
            LOG.warning("Rollback failed: " + e.getMessage());
        }
    }

    protected void close(Connection con) {
        if (con == null) return;
        try {
            con.close();
        } catch (SQLException e) {
            LOG.warning("Close failed: " + e.getMessage());
        }
    }
}
