package dev.fungus.hearts;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.LivingEntity;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DamageCooldownTest {
    @Test void theSameCooldownAsTheVanillaHudTriggersDamageAndEligibleHealingFlashes() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        LivingEntity entity = mock(LivingEntity.class);
        when(entity.getInvulnerableTime()).thenReturn(20);
        assertFalse(HeartPlatform.invulnerable(entity));
        when(entity.getInvulnerableTime()).thenReturn(0);

        HealthHistory history = new HealthHistory();
        history.update(20, 20, 0);
        entity.damageCooldownTime = 20;
        history.update(10, 20, 1, HeartPlatform.invulnerable(entity));
        assertTrue(history.flashing(4));
        history.update(10, 20, 10, false);
        history.update(10, 20, 22, false);
        history.update(14, 20, 23, HeartPlatform.invulnerable(entity));
        assertTrue(history.flashing(23));
        assertFalse(history.flashing(33));
    }
}
