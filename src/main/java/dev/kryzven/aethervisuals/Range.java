package dev.kryzven.aethervisuals;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

/** Slider limits; also enforced on load and on everything received over the network. */
@Retention(RetentionPolicy.RUNTIME)
public @interface Range {
    float min();
    float max();
}
