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

import ch.qos.logback.core.pattern.DynamicConverter;
import io.bootique.ModuleExtender;
import io.bootique.di.Binder;
import io.bootique.di.MapBuilder;
import io.bootique.di.TypeLiteral;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * @since 4.0
 */
@SuppressWarnings("rawtypes")
public class LogbackModuleExtender extends ModuleExtender<LogbackModuleExtender> {

    static final TypeLiteral<Supplier<DynamicConverter>> CONVERTER_SUPPLIER_TYPE = new TypeLiteral<>() {
    };

    private MapBuilder<String, Supplier<DynamicConverter>> converters;

    public LogbackModuleExtender(Binder binder) {
        super(binder);
    }

    @Override
    public LogbackModuleExtender initAllExtensions() {
        contributeConverters();
        return this;
    }

    /**
     * Registers a custom Logback pattern conversion word that can be used in any "logFormat" in the app config.
     * Both standalone words ("%word", e.g. a {@link ch.qos.logback.classic.pattern.ClassicConverter}) and wrapping
     * words ("%word(..)", a {@link ch.qos.logback.core.pattern.CompositeConverter}) are supported, with or without
     * options ("%word{a, b}"). A contributed word may replace one of the Logback built-in words.
     *
     * @param word      conversion word as it appears in the pattern, without the leading "%"
     * @param converter a supplier of converter instances. It must return a new instance on every call, as Logback
     *                  creates a converter per occurrence of the word in a pattern.
     */
    public LogbackModuleExtender addConverter(String word, Supplier<DynamicConverter> converter) {
        Objects.requireNonNull(converter, "Null 'converter'");
        contributeConverters().putInstance(validateWord(word), converter);
        return this;
    }

    /**
     * Registers a custom Logback pattern conversion word, whose converters are produced by a supplier of the
     * specified type. The supplier is created by Bootique DI, so it can inject dependencies to pass to the converters.
     * Its {@link Supplier#get()} method must return a new converter instance on every call.
     *
     * @param word         conversion word as it appears in the pattern, without the leading "%"
     * @param supplierType a type of the converter supplier, instantiated via DI
     * @see #addConverter(String, Supplier)
     */
    public LogbackModuleExtender addConverter(String word, Class<? extends Supplier<DynamicConverter>> supplierType) {
        Objects.requireNonNull(supplierType, "Null 'supplierType'");
        contributeConverters().put(validateWord(word), supplierType);
        return this;
    }

    private static String validateWord(String word) {
        Objects.requireNonNull(word, "Null 'word'");
        if (word.isEmpty() || word.startsWith("%")) {
            throw new IllegalArgumentException("Invalid conversion word '" + word + "'. Must be non-empty and must not start with '%'");
        }
        return word;
    }

    private MapBuilder<String, Supplier<DynamicConverter>> contributeConverters() {
        return converters != null
                ? converters
                : (converters = newMap(TypeLiteral.of(String.class), CONVERTER_SUPPLIER_TYPE));
    }
}
