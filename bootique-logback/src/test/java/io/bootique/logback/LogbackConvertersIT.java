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

import ch.qos.logback.classic.pattern.ClassicConverter;
import ch.qos.logback.classic.pattern.MessageConverter;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.pattern.CompositeConverter;
import ch.qos.logback.core.pattern.DynamicConverter;
import io.bootique.BQModule;
import io.bootique.junit.BQTest;
import io.bootique.junit.BQTestFactory;
import io.bootique.junit.BQTestTool;
import io.bootique.logback.unit.LogTester;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;

@BQTest
public class LogbackConvertersIT {

    @BQTestTool
    final BQTestFactory testFactory = new BQTestFactory().autoLoadModules();

    @BQTestTool
    final LogTester logTester = new LogTester(testFactory, "target/logs");

    // two separate modules contributing a word each
    final BQModule tagModule = b -> LogbackModule.extend(b).addConverter("tag", TagConverter::new);
    final BQModule upperModule = b -> LogbackModule.extend(b).addConverter("upper", UpperConverter::new);

    @Test
    public void standaloneAndWrapping() {

        Map<String, String> logs = logTester.run(
                "classpath:io/bootique/logback/test-converters.yml",
                l -> l.info("hello"),
                tagModule,
                upperModule);

        // shared "log.logFormat"
        assertEquals("HELLO [a|b]", logs.get("converters-shared.log"));

        // "appenders[].logFormat"
        assertEquals("[] ROOT: hello", logs.get("converters-appender.log"));

        // "appenders[].layout.logFormat"
        assertEquals("[Z] hello", logs.get("converters-layout.log"));

        // patterns without custom words are unaffected
        assertEquals("ROOT: hello", logs.get("converters-plain.log"));
    }

    @Test
    public void standaloneAndWrapping_AfterContextReset() {

        // each run resets the JVM-wide context. Make sure the words survive repeated configuration
        logTester.run("classpath:io/bootique/logback/test-converters.yml", l -> l.info("one"), tagModule, upperModule);
        Map<String, String> logs = logTester.run(
                "classpath:io/bootique/logback/test-converters.yml",
                l -> l.info("two"),
                tagModule,
                upperModule);

        // the log file is appended to by both runs
        assertEquals("ONE [a|b]\nTWO [a|b]", logs.get("converters-shared.log"));
    }

    @Test
    public void replaceBuiltInWord() {

        String log = logTester.run(
                "classpath:io/bootique/logback/test-converters-override.yml",
                "converters-override.log",
                l -> l.info("password=secret"),
                b -> LogbackModule.extend(b).addConverter("m", MaskingConverter::new));

        List<String> lines = log.lines().toList();
        assertEquals(List.of(
                "LogbackContextFactory: Logback built-in pattern word '%m' is replaced by a custom converter",
                "ROOT: password=***"), lines);
    }

    @Test
    public void supplierType() {

        String log = logTester.run(
                "classpath:io/bootique/logback/test-converters-override.yml",
                "converters-override.log",
                l -> l.info("password=secret"),
                b -> {
                    b.bind(Mask.class).toInstance(new Mask("###"));
                    LogbackModule.extend(b).addConverter("m", MaskingConverterSupplier.class);
                });

        assertEquals("ROOT: password=###", log.lines().toList().get(1));
    }

    public record Mask(String value) {
    }

    @SuppressWarnings("rawtypes")
    public static class MaskingConverterSupplier implements Supplier<DynamicConverter> {

        private final Mask mask;

        @Inject
        public MaskingConverterSupplier(Mask mask) {
            this.mask = mask;
        }

        @Override
        public DynamicConverter get() {
            return new MaskingConverter(mask.value());
        }
    }

    public static class TagConverter extends ClassicConverter {

        @Override
        public String convert(ILoggingEvent event) {
            List<String> options = getOptionList();
            return "[" + (options != null ? String.join("|", options) : "") + "]";
        }
    }

    public static class UpperConverter extends CompositeConverter<ILoggingEvent> {

        @Override
        protected String transform(ILoggingEvent event, String in) {
            return in.toUpperCase();
        }
    }

    public static class MaskingConverter extends MessageConverter {

        private final String mask;

        public MaskingConverter() {
            this("***");
        }

        public MaskingConverter(String mask) {
            this.mask = mask;
        }

        @Override
        public String convert(ILoggingEvent event) {
            return super.convert(event).replace("secret", mask);
        }
    }
}
