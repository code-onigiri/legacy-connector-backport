package dev.modding.legacyconnector.host.render;

import com.google.common.collect.ImmutableMap;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;

/** Vertex formats and elements a mod makes itself. In 1.21.1 an element has an id and there are 32 of them; 1.20.1 has no ids. */
public final class Formats {
    public static final int MAX_COUNT = 32;
    private static final VertexFormatElement[] BY_ID = new VertexFormatElement[MAX_COUNT];

    static {
        BY_ID[0] = DefaultVertexFormat.ELEMENT_POSITION;
        BY_ID[1] = DefaultVertexFormat.ELEMENT_COLOR;
        BY_ID[2] = DefaultVertexFormat.ELEMENT_UV0;
        BY_ID[3] = DefaultVertexFormat.ELEMENT_UV1;
        BY_ID[4] = DefaultVertexFormat.ELEMENT_UV2;
        BY_ID[5] = DefaultVertexFormat.ELEMENT_NORMAL;
    }

    private Formats() {
    }

    public static VertexFormatElement byId(int id) {
        return BY_ID[id];
    }

    public static VertexFormatElement register(int id, int index, VertexFormatElement.Type type, VertexFormatElement.Usage usage, int count) {
        if (BY_ID[id] != null) throw new IllegalArgumentException("Duplicate element registration for: " + id);
        return BY_ID[id] = new Element(index, type, usage, count);
    }

    /** One of several alike in a format: equal only to itself, so that its offset can be found. */
    private static final class Element extends VertexFormatElement {
        Element(int index, Type type, Usage usage, int count) {
            super(index, type, usage, count);
        }

        @Override
        public boolean equals(Object o) {
            return this == o;
        }

        @Override
        public int hashCode() {
            return System.identityHashCode(this);
        }
    }

    public static final class Builder {
        private final ImmutableMap.Builder<String, VertexFormatElement> elements = ImmutableMap.builder();
        private int paddings;

        public Builder add(String name, VertexFormatElement element) {
            elements.put(name, element);
            return this;
        }

        public Builder padding(int bytes) {
            for (int i = 0; i < bytes; i++) elements.put(paddings++ == 0 ? "Padding" : "Padding" + paddings, DefaultVertexFormat.ELEMENT_PADDING);
            return this;
        }

        public VertexFormat build() {
            return new VertexFormat(elements.build());
        }
    }
}
