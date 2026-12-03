package org.gratefulcoast.plugin.util;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;

public class IdCount {

    public static final BuilderCodec<IdCount> CODEC =
            BuilderCodec.builder(IdCount.class, IdCount::new)
                    .append(new KeyedCodec<>("Id", Codec.STRING, false),
                            (p, v) -> p.id = v, p -> p.id).add()
                    .append(new KeyedCodec<>("Count", Codec.LONG, false),
                            (p, v) -> p.count = v, p -> p.count).add()
                    .build();

    private String id = "";
    private long count = 0L;

    public IdCount() {}

    public IdCount(String id, long count) {
        this.id = id;
        this.count = count;
    }

    public String getId() { return id; }
    public long getCount() { return count; }
    public void setCount(long count) { this.count = count; }
}