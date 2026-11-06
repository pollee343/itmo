package ru.itmo.serv1.config;

import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import ru.itmo.serv1.model.Person;

import java.util.Properties;

public class HibernateConfig implements AutoCloseable {
    private final Configuration configuration;
    private SessionFactory sessionFactory;
    private boolean closed;

    public HibernateConfig() {
        this(connectionOverrides());
    }

    public HibernateConfig(Properties overrides) {
        configuration = new Configuration()
                .addAnnotatedClass(Person.class)
                .addProperties(overrides);
    }

    private static Properties connectionOverrides() {
        Properties overrides = new Properties();
        override(overrides, "url", "url");
        override(overrides, "user", "username");
        override(overrides, "password", "password");
        return overrides;
    }

    private static void override(Properties overrides, String name, String hibernateName) {
        String value = System.getProperty("serv1.db." + name);
        if (value == null) value = System.getenv("SERV1_DB_" + name.toUpperCase(java.util.Locale.ROOT));
        if (value != null) overrides.setProperty("hibernate.connection." + hibernateName, value);
    }

    public synchronized SessionFactory sessionFactory() {
        if (closed) throw new IllegalStateException("Hibernate configuration is closed");
        if (sessionFactory == null) sessionFactory = configuration.buildSessionFactory();
        return sessionFactory;
    }

    @Override
    public synchronized void close() {
        closed = true;
        if (sessionFactory != null) {
            sessionFactory.close();
            sessionFactory = null;
        }
    }
}
