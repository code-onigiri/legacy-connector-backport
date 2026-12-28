package dev.modding.legacyconnector.compat.jdk;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.Marker;
import org.apache.logging.log4j.message.Message;
import org.apache.logging.log4j.message.MessageFactory;
import org.apache.logging.log4j.spi.AbstractLogger;
import org.apache.logging.log4j.spi.ExtendedLoggerWrapper;

public class AbstractLoggerWrapper extends ExtendedLoggerWrapper {
    protected final AbstractLogger logger;

    public AbstractLoggerWrapper(AbstractLogger logger, String name, MessageFactory messageFactory) {
        super(logger, name, messageFactory);
        this.logger = logger;
    }

    public void log(Marker marker, String fqcn, Level level, Message message, Throwable throwable) {
        logMessage(fqcn, level, marker, message, throwable);
    }
}
