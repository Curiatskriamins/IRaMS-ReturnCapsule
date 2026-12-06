package com.curiats.returncapsule.compat.gecko;

import com.curiats.returncapsule.client.OrderMarkGeoLayer;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/**
 * Attaches the Order Mark layer to GeckoLib renderers.
 *
 * This class is only touched when GeckoLib is loaded; keeping it separate from the
 * event handler means a pack without GeckoLib never loads the referencing classes.
 */
public final class GeckoOrderMark {
    private GeckoOrderMark() {
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void attach(Object renderer) {
        if (!(renderer instanceof GeoEntityRenderer geo)) {
            return;
        }
        geo.addRenderLayer(new OrderMarkGeoLayer((software.bernie.geckolib.renderer.GeoRenderer) geo));
    }

    public static boolean isGecko(Object renderer) {
        return renderer instanceof GeoEntityRenderer;
    }
}
