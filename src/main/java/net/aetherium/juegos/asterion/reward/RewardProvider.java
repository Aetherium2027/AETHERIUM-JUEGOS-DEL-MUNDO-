package net.aetherium.juegos.asterion.reward;

import java.util.UUID;

/**
 * Adaptador económico. La implementación por defecto no entrega objetos ni moneda.
 * La integración con AETHERIUM-ECONOMY-AC se añadirá cuando exista un contrato estable.
 */
public interface RewardProvider {
    RewardResult award(UUID playerId, String matchId, String rewardKey, long amount);

    record RewardResult(boolean accepted, String transactionId, String message) { }
}
