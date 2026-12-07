//? if forge {
/*
package org.bitwisemadness.abilitycore.registry;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Decoder;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapLike;
import java.util.Map;
import org.jetbrains.annotations.ApiStatus;

/^*
 * Strict present-key validation for the datapack overlay codecs.
 *
 * <p>This line's DFU (6.0.8, the 1.20.1 build) treats an optional field
 * whose <b>value</b> fails to decode as if the key were absent - the record
 * silently drops the bad value. The neoforge line's DFU propagates that
 * failure, which is the fail-closed contract both lines document ("unknown
 * triggers/kinds/axes fail at decode, so a bad file fails to the base").
 * This wrapper restores it: every known key present in the input must decode
 * through its own codec, and a failure is reported instead of swallowed.
 * Unknown keys keep DFU's ignore rule - a no-op overlay object stays legal.</p>
 ^/
@ApiStatus.Internal
public final class StrictOptionalFields {

    private StrictOptionalFields() {
    }

    /^*
     * Wraps {@code inner} so each known {@code key} present in a map-shaped
     * input must decode through its own codec before the inner codec runs.
     *
     * @param inner  the record codec to protect (its encoder is untouched)
     * @param fields known key to value codec, mirroring the record's fields
     * @return the guarded codec
     ^/
    public static <T> Codec<T> rejectingBrokenValues(Codec<T> inner,
            Map<String, Codec<?>> fields) {
        return Codec.of(inner, new Decoder<T>() {
            @Override
            public <T2> DataResult<Pair<T, T2>> decode(DynamicOps<T2> ops, T2 input) {
                DataResult<MapLike<T2>> map = ops.getMap(input);
                MapLike<T2> present = map.result().orElse(null);
                if (present != null) {
                    for (Map.Entry<String, Codec<?>> field : fields.entrySet()) {
                        T2 value = present.get(field.getKey());
                        if (value == null) {
                            continue; // absent key: optional by design
                        }
                        DataResult<?> decoded = field.getValue().decode(ops, value);
                        if (decoded.result().isEmpty()) {
                            return DataResult.error(() -> "invalid value for '"
                                    + field.getKey() + "': " + decoded.error().orElse(null));
                        }
                    }
                }
                return inner.decode(ops, input);
            }
        });
    }
}

*/
//?}
