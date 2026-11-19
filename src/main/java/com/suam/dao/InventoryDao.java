package com.suam.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;

/**
 * Writes to the append-only stock ledger. Always called inside the same transaction
 * that changes products.stock_quantity, so the two can never disagree.
 */
public class InventoryDao {

    public void insertMovement(Connection c, long productId, String type, int change, int previous,
                               String referenceType, Long referenceId, long userId, String notes)
            throws SQLException {
        String sql = """
                INSERT INTO inventory_transactions
                    (product_id, transaction_type, quantity_change, previous_quantity, new_quantity,
                     reference_type, reference_id, user_id, notes)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, productId);
            ps.setString(2, type);
            ps.setInt(3, change);
            ps.setInt(4, previous);
            ps.setInt(5, previous + change);
            ps.setString(6, referenceType);
            if (referenceId == null) ps.setNull(7, Types.BIGINT); else ps.setLong(7, referenceId);
            ps.setLong(8, userId);
            ps.setString(9, notes);
            ps.executeUpdate();
        }
    }
}
