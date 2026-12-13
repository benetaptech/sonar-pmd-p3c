/*
 * SonarQube PMD Plugin
 * Copyright (C) 2012-2019 SonarSource SA
 * mailto:info AT sonarsource DOT com
 *
 * This program is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with this program; if not, write to the Free Software Foundation,
 * Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301, USA.
 */
package org.sonar.plugins.pmd;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * Regression guard for the "Unsupported class file major version 65" failure.
 *
 * <p>PMD 6.55 transitively pulls ASM 9.4, whose ClassReader only accepts class
 * files up to major 64 (Java 20). PMD type resolution ({@code PMDASMClassLoader})
 * reads classpath .class files via ASM, so analysing a project compiled with a
 * newer JDK throws and the source file is silently ignored. The root pom pins
 * the ASM family to 9.9.1 (up to major 69 / Java 25); these tests fail if that
 * override is lost.</p>
 */
class AsmBytecodeCompatibilityTest {

    private static final int JAVA_21_MAJOR = 65;
    private static final int JAVA_25_MAJOR = 69;

    @Test
    void asm_reads_java21_class_files() {
        assertReadable(classFile(JAVA_21_MAJOR), JAVA_21_MAJOR);
    }

    @Test
    void asm_reads_java25_class_files() {
        assertReadable(classFile(JAVA_25_MAJOR), JAVA_25_MAJOR);
    }

    @Test
    void bundled_asm_version_is_new_enough_for_java21() {
        // ASM 9.5 was the first release accepting major 65. If the override in
        // the root pom is removed, the two tests above throw IllegalArgumentException.
        Throwable thrown = catchThrowable(() -> assertReadable(classFile(JAVA_21_MAJOR), JAVA_21_MAJOR));
        assertThat(thrown).as("ASM must parse Java 21 class files (major 65)").isNull();
    }

    private static void assertReadable(byte[] bytecode, int expectedMajor) {
        ClassReader reader = new ClassReader(bytecode);
        assertThat((int) reader.readShort(6)).isEqualTo(expectedMajor);
        reader.accept(new ClassVisitor(Opcodes.ASM9) {
        }, 0);
    }

    private static byte[] classFile(int major) {
        ClassWriter writer = new ClassWriter(0);
        writer.visit(major, Opcodes.ACC_PUBLIC | Opcodes.ACC_SUPER, "sample/Modern", null, "java/lang/Object", null);
        writer.visitEnd();
        return writer.toByteArray();
    }
}
