package com.hastane.db;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * SINGLETON deseni.
 * <p>
 * Uygulamadaki tüm veri erişimi tek bir veritabanı bağlantısı üzerinden yürür.
 * SQLite tek dosyalı bir veritabanı olduğundan birden fazla bağlantı açmak
 * kilitlenme (SQLITE_BUSY) ve tutarsız transaction sorunlarına yol açar.
 * Bu sınıf bağlantının yalnızca bir kez oluşturulmasını, şemanın bir kez
 * kurulmasını ve transaction yönetiminin tek noktadan yapılmasını garanti eder.
 */
public final class DatabaseManager {

    /** Veritabanı dosyasının yolu -Dhastane.db=... ile değiştirilebilir. */
    public static final String DB_PATH_PROPERTY = "hastane.db";
    private static final String DEFAULT_DB_PATH = "data/hastane.db";

    public static final java.util.Locale TR = java.util.Locale.forLanguageTag("tr-TR");

    private static volatile DatabaseManager instance;

    private final Connection connection;
    private int transactionDepth = 0;

    private DatabaseManager(String dbPath) {
        try {
            Path parent = Paths.get(dbPath).toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            connection = DriverManager.getConnection("jdbc:sqlite:" + dbPath);
            try (Statement st = connection.createStatement()) {
                st.execute("PRAGMA foreign_keys = ON");
            }
            registerTurkishCaseFunctions();
            createSchema();
        } catch (SQLException | IOException e) {
            throw new DataAccessException("Veritabanına bağlanılamadı: " + e.getMessage(), e);
        }
    }

    /**
     * SQLite'ın yerleşik lower()/upper() fonksiyonları yalnızca ASCII harfleri dönüştürür
     * ("Çelik" → "Çelik"). Türkçe aramaların doğru çalışması için Java'nın tr-TR kurallarıyla
     * çalışan sürümleri aynı adla kaydedilir.
     */
    private void registerTurkishCaseFunctions() throws SQLException {
        org.sqlite.Function.create(connection, "lower", new org.sqlite.Function() {
            @Override
            protected void xFunc() throws SQLException {
                String v = value_text(0);
                result(v == null ? null : v.toLowerCase(TR));
            }
        });
        org.sqlite.Function.create(connection, "upper", new org.sqlite.Function() {
            @Override
            protected void xFunc() throws SQLException {
                String v = value_text(0);
                result(v == null ? null : v.toUpperCase(TR));
            }
        });
    }

    public static DatabaseManager getInstance() {
        DatabaseManager local = instance;
        if (local == null) {
            synchronized (DatabaseManager.class) {
                local = instance;
                if (local == null) {
                    String path = System.getProperty(DB_PATH_PROPERTY, DEFAULT_DB_PATH);
                    instance = local = new DatabaseManager(path);
                }
            }
        }
        return local;
    }

    /** Testlerde farklı bir veritabanı dosyasıyla yeniden başlatmak için. */
    public static synchronized void reset() {
        if (instance != null) {
            try {
                instance.connection.close();
            } catch (SQLException ignored) {
                // kapanışta oluşan hata önemsizdir
            }
            instance = null;
        }
    }

    public Connection getConnection() {
        return connection;
    }

    private void createSchema() throws SQLException, IOException {
        try (InputStream in = DatabaseManager.class.getResourceAsStream("/schema.sql")) {
            if (in == null) {
                throw new IOException("schema.sql bulunamadı");
            }
            String sql = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            StringBuilder cleaned = new StringBuilder();
            for (String line : sql.split("\n")) {
                if (!line.trim().startsWith("--")) {
                    cleaned.append(line).append('\n');
                }
            }
            try (Statement st = connection.createStatement()) {
                for (String stmt : cleaned.toString().split(";")) {
                    if (!stmt.isBlank()) {
                        st.execute(stmt);
                    }
                }
            }
        }
    }

    /** İç içe çağrılabilen transaction yardımcı metodu. */
    public void inTransaction(SqlWork work) {
        boolean outermost = transactionDepth == 0;
        try {
            if (outermost) {
                connection.setAutoCommit(false);
            }
            transactionDepth++;
            work.run();
            transactionDepth--;
            if (outermost) {
                connection.commit();
            }
        } catch (SQLException | RuntimeException e) {
            transactionDepth = Math.max(0, transactionDepth - 1);
            if (outermost) {
                rollbackQuietly();
            }
            if (e instanceof RuntimeException re) {
                throw re;
            }
            throw new DataAccessException("Veritabanı işlemi başarısız: " + e.getMessage(), e);
        } finally {
            if (outermost) {
                try {
                    connection.setAutoCommit(true);
                } catch (SQLException ignored) {
                    // bağlantı zaten kapalı olabilir
                }
            }
        }
    }

    private void rollbackQuietly() {
        try {
            connection.rollback();
        } catch (SQLException ignored) {
            // geri alma başarısızsa yapılacak bir şey yok
        }
    }

    @FunctionalInterface
    public interface SqlWork {
        void run() throws SQLException;
    }
}
