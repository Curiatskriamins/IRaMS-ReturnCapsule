package com.curiats.returncapsule.event;

/**
 * Marks an armour piece as part of a damage conversion protection set.
 *
 * <p>Any future set only has to implement this interface on its pieces; the inhibitor treats a full armour set of
 * marked pieces the same way as the standard issue set.</p>
 */
public interface ProtectionSetMarker {
}
