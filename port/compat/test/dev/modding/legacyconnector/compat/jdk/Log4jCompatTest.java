package dev.modding.legacyconnector.compat.jdk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.modding.legacyconnector.loader.LegacyVersion;
import dev.modding.legacyconnector.loader.transform.JavaCompatRedirects;
import dev.modding.legacyconnector.loader.transform.LegacyRemapper;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicReference;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.MarkerManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.DefaultConfiguration;
import org.apache.logging.log4j.core.config.Property;
import org.apache.logging.log4j.message.SimpleMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

class Log4jCompatTest {
    @Test
    void redirectsLegacyFactoryDescriptors() {
        String core = "org/apache/logging/log4j/core/";
        String rolling = core + "appender/rolling/";
        String config = "L" + core + "config/Configuration;";
        String string = "Ljava/lang/String;";
        checkFactory(rolling + "OnStartupTriggeringPolicy", "createPolicy", "()", "createStartupPolicy");
        checkFactory(rolling + "DefaultRolloverStrategy", "createStrategy", "(" + string.repeat(4) + config + ")",
                "createRolloverStrategy");
        checkFactory(core + "appender/RollingRandomAccessFileAppender", "createAppender",
                "(" + string.repeat(5) + "L" + rolling + "TriggeringPolicy;L" + rolling + "RolloverStrategy;L"
                        + core + "Layout;L" + core + "Filter;" + string.repeat(3) + config + ")", "createRollingAppender");
    }

    private static void checkFactory(String owner, String name, String arguments, String helper) {
        String descriptor = arguments + "L" + owner + ";";
        ClassNode node = new ClassNode();
        node.name = "test/LegacyLogger";
        MethodNode method = new MethodNode(Opcodes.ACC_STATIC, "factory", descriptor, null, null);
        node.methods.add(method);
        method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, owner, name, descriptor, false));
        assertEquals(1, JavaCompatRedirects.apply(node));
        MethodInsnNode call = (MethodInsnNode) method.instructions.getFirst();
        assertEquals(Opcodes.INVOKESTATIC, call.getOpcode());
        assertEquals(Type.getInternalName(Log4jCompat.class), call.owner);
        assertEquals(helper, call.name);
        assertEquals(descriptor, call.desc);
        assertTrue(java.util.Arrays.stream(Log4jCompat.class.getMethods())
                .anyMatch(m -> m.getName().equals(helper) && Type.getMethodDescriptor(m).equals(descriptor)));
    }

    @Test
    void rollingAppenderRollsAnExistingFileAndKeepsWriting(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("current.log");
        Path archive = dir.resolve("old-1.log");
        Files.writeString(file, "previous run");
        Files.setLastModifiedTime(file, java.nio.file.attribute.FileTime.fromMillis(1000));
        var config = new DefaultConfiguration();
        var policy = Log4jCompat.createStartupPolicy();
        var strategy = Log4jCompat.createRolloverStrategy("2", "1", "max", null, config);
        assertEquals(2, strategy.getMaxIndex());
        var appender = Log4jCompat.createRollingAppender(file.toString(), dir.resolve("old-%i.log").toString(), null, "rolling",
                null, policy, strategy, null, null, null, null, null, config);
        assertNotNull(appender);
        appender.start();
        try {
            appender.append(org.apache.logging.log4j.core.impl.Log4jLogEvent.newBuilder().setLevel(Level.INFO)
                    .setMessage(new SimpleMessage("current run")).build());
        } finally {
            appender.stop();
        }
        assertEquals("previous run", Files.readString(archive));
        assertTrue(Files.readString(file).contains("current run"));
        assertNull(Log4jCompat.createRollingAppender(null, null, null, "invalid", null, policy, strategy, null, null,
                null, null, null, config));
    }

    @Test
    void rollingAppenderDoesNotRollAnEmptyFile(@TempDir Path dir) throws Exception {
        Path file = Files.createFile(dir.resolve("current.log"));
        Files.setLastModifiedTime(file, java.nio.file.attribute.FileTime.fromMillis(1000));
        var appender = Log4jCompat.createRollingAppender(file.toString(), dir.resolve("old-%i.log").toString(), null, "rolling",
                null, Log4jCompat.createStartupPolicy(), null, null, null, null, null, null, new DefaultConfiguration());
        assertNotNull(appender);
        appender.start();
        try {
            assertTrue(Files.notExists(dir.resolve("old-1.log")));
            assertEquals(0, Files.size(file));
        } finally {
            appender.stop();
        }
    }

    @Test
    void remapsLegacyWrapperAndForwardsLogMetadata() {
        var remapper = new LegacyRemapper(LegacyVersion.V1_7_10, null, null, null);
        assertEquals(Type.getInternalName(AbstractLoggerWrapper.class),
                remapper.map("org/apache/logging/log4j/spi/AbstractLoggerWrapper"));
        try (LoggerContext context = new LoggerContext("legacy-wrapper-test")) {
            var logger = context.getLogger("delegate");
            AtomicReference<LogEvent> received = new AtomicReference<>();
            var appender = new AbstractAppender("capture", null, null, false, Property.EMPTY_ARRAY) {
                @Override
                public void append(LogEvent event) {
                    received.set(event.toImmutable());
                }
            };
            appender.start();
            logger.addAppender(appender);
            logger.setAdditive(false);
            var wrapper = new AbstractLoggerWrapper(logger, "wrapper", logger.getMessageFactory());
            assertEquals("wrapper", wrapper.getName());
            var marker = MarkerManager.getMarker("LEGACY");
            assertEquals(logger.isErrorEnabled(marker), wrapper.isErrorEnabled(marker));
            var cause = new IllegalStateException("legacy");
            wrapper.log(marker, getClass().getName(), Level.ERROR, new SimpleMessage("forwarded"), cause);
            LogEvent event = received.get();
            assertNotNull(event);
            assertSame(marker, event.getMarker());
            assertSame(cause, event.getThrown());
            assertEquals(getClass().getName(), event.getLoggerFqcn());
            assertEquals("forwarded", event.getMessage().getFormattedMessage());
        }
    }
}
