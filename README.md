# BDSpe-DM1

Projet de Bases de Données Spécialisées - DM1. 

## Structure du projet (pour l'instant)

```bash
C:.
│   communes.rdf
│   gares.rdf
│   README.md
│
├───data
│       adresses-des-bibliotheques-publiques.csv
│       base_etablissement_par_tranche_effectif.csv
│       communes-france-2025.csv
│       gares-de-voyageurs.csv
│       preprocess.ipynb
│
└───tarql
        communes.rq
        gares.rq
```

- `data` contient les csv.
- `tarql` contient les scripts en tarql.

## Exécuter les tarql

```bash
tarql [--delimiter ";"] ['encoding "UTF-8'] "absolute_path/to/.rq" "absolute_path/to/.csv" [> output.rdf]
```
Exemple pour gares.rdf:
```bash
tarql --delimiter ";" --encoding "UTF-8" "tarql\gares.rq" "data\gares-de-voyageurs.csv"
```

```bash
Start-Process -FilePath tarql -ArgumentList '--encoding','UTF-8','tarql/communes.rq','data/communes-france-2025.csv' -NoNewWindow -RedirectStandardOutput communes.ttl -Wait  
```

```bash
Start-Process -FilePath tarql -ArgumentList '--delimiter','";"','--encoding','UTF-8','tarql/gares.rq','data/gares-de-voyageurs.csv' -NoNewWindow -RedirectStandardOutput rdf/gares.ttl -Wait
```

```bash
Start-Process -FilePath tarql -ArgumentList '--delimiter','";"','--encoding','UTF-8','tarql/eglises.rq','data/eglises-de-france.csv' -NoNewWindow -RedirectStandardOutput rdf/eglises.ttl -Wait
```

Ensuite pour chercher les liens entre Insee, UIC vers Wikidata par exemple:

```sparql
SELECT ?uic ?wikidata
WHERE {
  ?wikidata wdt:P722 ?uic .
  ?wikidata wdt:P17 wd:Q142 .   # pays = France
}
```

Pour Mérimée ID, voir P380
```sparql
SELECT ?merimee ?wikidata ?cdf
WHERE {
  ?wikidata wdt:P380 ?merimee .
  ?wikidata wdt:P17 wd:Q142.
  ?wikidata wdt:P31 wd:Q16970.

  OPTIONAL {
    ?wikidata wdt:P3963 ?cdf .
  }
}
```

Pour code commune INSEE, voir P374
```sparql
SELECT ?insee ?wikidata ?geonames ?bnf WHERE {
  ?wikidata wdt:P374 ?insee. 
  ?wikidata wdt:P1566 ?geonames .
  ?wikidata wdt:P268 ?bnf.
}
```

```sparql

SELECT ?departement ?departementLabel ?codeInsee ?geonamesId WHERE {
  ?departement wdt:P31 wd:Q6465 .  # Instance de département français
  ?departement wdt:P2586 ?codeInsee .  # Code INSEE du département
  ?departement wdt:P1566 ?geonamesId .  # Identifiant GeoNames
  
  SERVICE wikibase:label { bd:serviceParam wikibase:language "fr". }
}
ORDER BY ?codeInsee
```

```sparql
SELECT ?region ?regionLabel ?codeInsee ?geonamesId WHERE {
  ?region wdt:P31 wd:Q36784 .  # Instance de région française
  ?region wdt:P2585 ?codeInsee .  # Code INSEE de la région
  
  OPTIONAL { ?region wdt:P1566 ?geonamesId . }  # Identifiant GeoNames (optionnel)
  
  SERVICE wikibase:label { bd:serviceParam wikibase:language "fr". }
}
ORDER BY ?codeInsee
```