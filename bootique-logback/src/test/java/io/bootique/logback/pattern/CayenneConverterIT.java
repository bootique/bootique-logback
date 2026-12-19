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

package io.bootique.logback.pattern;

import io.bootique.junit.BQTest;
import io.bootique.junit.BQTestFactory;
import io.bootique.junit.BQTestTool;
import io.bootique.logback.unit.LogTester;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@BQTest
public class CayenneConverterIT {

    @BQTestTool
    final BQTestFactory testFactory = new BQTestFactory().autoLoadModules();

    @BQTestTool
    final LogTester logTester = new LogTester(testFactory, "target/logs");

    @Test
    public void onlyCayenneSqlLoggerIsColored() {

        String log = logTester.run(
                "classpath:io/bootique/logback/test-cayenne.yml",
                "cayenne.log",
                l -> {
                    l.getLoggerContext().getLogger("cayenne-sql").info("tx started");
                    l.getLoggerContext().getLogger("other").info("tx started");
                });

        assertEquals(List.of(
                "cayenne-sql: " + CayenneLogHighlighter.FAINT + "tx started" + CayenneLogHighlighter.RESET + " ",
                "other: tx started "), log.lines().toList());
    }
}
