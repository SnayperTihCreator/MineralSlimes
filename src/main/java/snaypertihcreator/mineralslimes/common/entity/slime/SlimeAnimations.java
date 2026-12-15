package snaypertihcreator.mineralslimes.common.entity.slime;

import org.jetbrains.annotations.NotNull;
import snaypertihcreator.mineralslimes.common.entity.slimes.AbstractSlimeEntity;
import snaypertihcreator.mineralslimes.common.slime.FaceExpression;
import snaypertihcreator.mineralslimes.common.slime.LocomotionType;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.HashMap;
import java.util.Map;

public class SlimeAnimations {
    public static final String CONTROLLER = "main";

    private final AbstractSlimeEntity slime;
    private final Map<String, RawAnimation> cache = new HashMap<>();
    private FaceExpression keyframeFace;

    public SlimeAnimations(AbstractSlimeEntity slime) {
        this.slime = slime;
    }

    public RawAnimation loop(String name) {
        return cache.computeIfAbsent(name, n -> RawAnimation.begin().thenLoop(n));
    }

    public RawAnimation once(String name) {
        return cache.computeIfAbsent(name, n -> RawAnimation.begin().thenPlay(n));
    }

    public void register(AnimatableManager.ControllerRegistrar controllers) {
        var ctrl = new AnimationController<>(slime, CONTROLLER, 4, state -> {
            if (slime.feeding().isEating()) return state.setAndContinue(loop("eat"));
            if (slime.getLocomotion() == LocomotionType.ROLL) return state.setAndContinue(loop("roll"));

            return state.setAndContinue(loop("idle"));
        })
                .triggerableAnim("eat", once("eat"))
                .triggerableAnim("squash", once("squash"))
                .setCustomInstructionKeyframeHandler(event ->
                        handle(event.getKeyframeData().getInstructions()));

        for (String anim : slime.slimeType().extraAnimations()) {
            ctrl.triggerableAnim(anim, once(anim));
        }

        controllers.add(ctrl);
    }

    public void play(String name) {
        slime.triggerAnim(CONTROLLER, name);
    }

    private void handle(@NotNull String instruction) {
        this.keyframeFace = switch (instruction) {
            case "face open"   -> FaceExpression.AWE;
            case "face chew"   -> FaceExpression.CHOMPING;
            case "face normal" -> FaceExpression.HAPPY;
            default -> this.keyframeFace;
        };
    }

    public FaceExpression keyframeFace() {
        return this.keyframeFace;
    }
}