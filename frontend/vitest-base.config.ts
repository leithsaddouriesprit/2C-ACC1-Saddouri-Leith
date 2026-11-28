import { defineConfig } from 'vitest/config';

// Configuration Vitest complémentaire, chargée par "runnerConfig" (angular.json).
// Les autres options de couverture (fichiers inclus, formats) sont dans angular.json.
export default defineConfig({
  test: {
    coverage: {
      // Produire lcov.info même si des tests échouent : la commande reste en échec,
      // mais Sonar peut mesurer la couverture réelle.
      reportOnFailure: true,
    },
  },
});
