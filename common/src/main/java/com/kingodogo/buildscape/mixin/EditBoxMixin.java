package com.kingodogo.buildscape.mixin;

import com.kingodogo.buildscape.adapter.client.FilteredEditBox;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.client.gui.components.EditBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(EditBox.class)
public abstract class EditBoxMixin implements FilteredEditBox {
    @Unique
    private Predicate<String> buildscape$filter;

    @Unique
    private Consumer<String> buildscape$userResponder;

    @Unique
    private boolean buildscape$filtering;

    @Override
    public void buildscape$setFilter(Predicate<String> filter) {
        this.buildscape$filter = filter;
        ((EditBox) (Object) this).setResponder(this.buildscape$userResponder);
    }

    @ModifyVariable(method = "setResponder(Ljava/util/function/Consumer;)V", at = @At("HEAD"), argsOnly = true)
    private Consumer<String> buildscape$composeFilterResponder(Consumer<String> responder) {
        this.buildscape$userResponder = responder;
        if (this.buildscape$filter == null) {
            return responder;
        }
        return value -> {
            if (this.buildscape$filtering) {
                return;
            }
            this.buildscape$filtering = true;
            try {
                Predicate<String> filter = this.buildscape$filter;
                String effective = value;
                if (filter != null && !filter.test(value)) {
                    StringBuilder accepted = new StringBuilder(value.length());
                    for (int i = 0; i < value.length(); i++) {
                        String candidate = accepted.toString() + value.charAt(i);
                        if (filter.test(candidate)) {
                            accepted.append(value.charAt(i));
                        }
                    }
                    effective = accepted.toString();
                    if (!effective.equals(value)) {
                        ((EditBox) (Object) this).setValue(effective);
                    }
                }
                Consumer<String> active = this.buildscape$userResponder;
                if (active != null) {
                    active.accept(effective);
                }
            } finally {
                this.buildscape$filtering = false;
            }
        };
    }
}
