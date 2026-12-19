/*
 * Licensed to ObjectStyle LLC under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ObjectStyle LLC licenses
 * this file to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */

package io.bootique.logback;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.core.pattern.DynamicConverter;
import io.bootique.BQModule;
import io.bootique.ModuleCrate;
import io.bootique.config.ConfigurationFactory;
import io.bootique.di.Binder;
import io.bootique.di.Provides;
import io.bootique.logback.pattern.CayenneConverter;

import jakarta.inject.Inject;
import jakarta.inject.Singleton;

import java.util.Map;
import java.util.function.Supplier;

public class LogbackModule implements BQModule {

    private static final String CONFIG_PREFIX = "log";

    /**
     * Returns an instance of {@link LogbackModuleExtender} used by downstream modules to load custom extensions of
     * the Logback integration. Should be invoked from a downstream Module's "configure" method.
     *
     * @param binder DI binder passed to the Module that invokes this method.
     * @return an instance of {@link LogbackModuleExtender} that can be used to load Logback custom extensions.
     * @since 4.0
     */
    public static LogbackModuleExtender extend(Binder binder) {
        return new LogbackModuleExtender(binder);
    }

    @Override
    public ModuleCrate crate() {
        return ModuleCrate.of(this)
                .description("Integrates Logback logging library")
                .config(CONFIG_PREFIX, LogbackContextFactory.class)
                .build();
    }

    @Override
    public void configure(Binder binder) {
        LogbackModule.extend(binder)
                .initAllExtensions()
                .addConverter("cayenne", CayenneConverter::new);

        // Binding a dummy class to trigger eager init of Logback as
        // @Provides below can not be invoked eagerly..
        binder.bind(LogInitTrigger.class).initOnStartup();
    }

    @Singleton
    @Provides
    @SuppressWarnings("rawtypes")
    Logger provideRootLogger(ConfigurationFactory configFactory, Map<String, Supplier<DynamicConverter>> converters) {
        return configFactory
                .config(LogbackContextFactory.class, CONFIG_PREFIX)
                .createRootLogger(converters);
    }

    static class LogInitTrigger {

        @Inject
        public LogInitTrigger(Logger rootLogger) {
            rootLogger.debug("Logback started");
        }
    }

}
