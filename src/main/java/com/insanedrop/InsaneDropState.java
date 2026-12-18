package com.insanedrop;

/** Extra info we store on each dropped item's render state. */
public interface InsaneDropState {
    boolean insanedrop$onGround();

    void insanedrop$setOnGround(boolean onGround);
}
