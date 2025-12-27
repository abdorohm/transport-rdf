But: Mode d'emploi pour inférences RDFS et requêtes

1) Compiler et exécuter l'utilitaire Java (utilise Apache Jena):

```bash
mvn compile exec:java -Dexec.mainClass="fr.bdspe.Rdfssparql" -Dexec.args="--data rdf/communes.ttl --schema rdfs/ontology.ttl --query query_infer/communes_infer_types.sparql --reasoner default --format text"
```

2) Pour obtenir uniquement les triplets dérivés (nouvelles assertions inférées), ajouter l'option `--newfacts`:

```bash
mvn compile exec:java -Dexec.mainClass="fr.bdspe.Rdfssparql" -Dexec.args="--data rdf/communes.ttl --schema rdfs/ontology.ttl --query query_infer/compare_types.sparql --reasoner default --newfacts --format text"
```

3) Ou bien regarder directement les différences entre la requête exécutée avec ou sans inférence en faisant varier les options `default` et `none` de `reasoner`
