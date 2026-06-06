package com.linhnh35.clockticking.config;

import org.flywaydb.core.Flyway;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.boot.sql.init.dependency.DatabaseInitializerDetector;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;

public class FlywayDatabaseInitializerDetector implements DatabaseInitializerDetector {

    @Override
    public Set<String> detect(ConfigurableListableBeanFactory beanFactory) {
        return new LinkedHashSet<>(Arrays.asList(
                beanFactory.getBeanNamesForType(Flyway.class, false, false)
        ));
    }
}
