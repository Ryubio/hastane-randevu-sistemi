package com.hastane.repository;

import com.hastane.db.DatabaseManager;
import com.hastane.model.Entity;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * TEMPLATE METHOD deseni (ek desen #2) - ABSTRACT CLASS #3.
 * <p>
 * Tüm repository'lerde CRUD işlemlerinin iskeleti aynıdır: doğrula → transaction aç →
 * kayıt yeniyse INSERT değilse UPDATE → id ata. Bu algoritma {@link #save(Entity)} gibi
 * {@code final} şablon metotlarda bir kez yazılır; tabloya özgü adımlar ({@link #mapRow},
 * {@link #insert}, {@link #update}, {@link #baseSelect}) alt sınıflara bırakılır.
 * <p>
 * Desen kullanılmasaydı: transaction, id atama ve satır okuma kodu her repository'de
 * kopyalanır, bir hatanın düzeltilmesi tüm sınıflarda ayrı ayrı yapılmak zorunda kalırdı.
 */
public abstract class AbstractRepository<T extends Entity> {

    // ---------- Alt sınıfların doldurması gereken adımlar ----------

    /** JOIN'ler dahil temel SELECT cümlesi (WHERE içermez). */
    protected abstract String baseSelect();

    /** findById için kullanılan, tablo önekli id sütunu (ör. "a.id"). */
    protected abstract String idColumn();

    /** Silme cümlesi; tek parametre olarak id alır. */
    protected abstract String deleteSql();

    protected abstract T mapRow(ResultSet rs) throws SQLException;

    /** Yeni kaydı ekler ve oluşan id değerini döndürür. */
    protected abstract int insert(T entity) throws SQLException;

    protected abstract void update(T entity) throws SQLException;

    // ---------- İsteğe bağlı kanca (hook) metotlar ----------

    protected String defaultOrderBy() {
        return "";
    }

    protected void beforeSave(T entity) {
        // varsayılan: ek işlem yok
    }

    // ---------- Şablon metotlar ----------

    public final T save(T entity) {
        beforeSave(entity);
        DatabaseManager.getInstance().inTransaction(() -> {
            if (entity.getId() == null) {
                entity.setId(insert(entity));
            } else {
                update(entity);
            }
        });
        return entity;
    }

    public final Optional<T> findById(int id) {
        return queryOne(baseSelect() + " WHERE " + idColumn() + " = ?", id);
    }

    public final List<T> findAll() {
        return query(baseSelect() + " " + defaultOrderBy());
    }

    public final void delete(int id) {
        DatabaseManager.getInstance().inTransaction(() -> JdbcHelper.execute(deleteSql(), id));
    }

    // ---------- Alt sınıflar için yardımcılar ----------

    protected final List<T> query(String sql, Object... params) {
        return JdbcHelper.query(sql, this::mapRow, params);
    }

    protected final Optional<T> queryOne(String sql, Object... params) {
        return JdbcHelper.queryOne(sql, this::mapRow, params);
    }

    protected final List<T> where(String condition, Object... params) {
        return query(baseSelect() + " WHERE " + condition + " " + defaultOrderBy(), params);
    }
}
