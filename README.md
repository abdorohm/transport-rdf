# BDSpe-DM1

Projet de Bases de Données Spécialisées - DM1. 

Ce projet se base sur l'extraction de données en ligne afin de les changer en RDF, de pouvoir faire des requêtes dessus, et de créer un schéma pour l'inférence.

Les données principales sont celles des communes de France, les gares de France et les églises de France.

Ce README sert uniquement à donner un court contexte au projet. Pour plus de détails, voir le rapport.

## Structure du projet (pour l'instant)

```bash
C:.
│   pom.xml
│   README.md
│
├───data
│       communes-france-2025.csv
│       eglises-de-france.csv
│       gares-de-voyageurs.csv
│       link-communes.csv
│       link-departements.csv
│       link-eglises.csv
│       link-gares.csv
│       link-regions.csv
│       preprocess.ipynb
│
├───data-a-supprimer
│       adresses-des-bibliotheques-publiques.csv
│       bibliotheques.rq
│       bibliotheques.ttl
│       bibliotheques_clean.csv
│       liste-des-immeubles-proteges-au-titre-des-monuments-historiques.csv
│
├───query
│       communes_avec_gare_ss_eglise.sparql
│       communes_sans_gares.sparql
│       eglises_15siecle.sparql
│       eglises_gare_colmar.sparql
│       eglise_diocese.sparql
│       gare.sparql
│       gares.sparql
│       gares_ardeche.sparql
│       gares_normandie.sparql
│       gare_eglises_50000.sparql
│       nb_eglises_regions.sparql
│       nb_gares_regions.sparql
│       nb_gare_eglise_val_doise.sparql
│       test_superclasses.sparql
│
├───query_infer
│       communes_infer.sparql
│
├───rdf
│       communes.ttl
│       eglises.ttl
│       gares.ttl
│       link-communes.ttl
│       link-departements.ttl
│       link-eglises.ttl
│       link-gares.ttl
│       link-regions.ttl
│
├───rdfs
│       ontology.ttl
│
├───src
│   │   Rdfssparql$Options.class
│   │
│   └───main
│       └───java
│           └───fr
│               └───bdspe
│                       Rdfssparql.java
│
├───target
│   │   bdspe-dm1-0.1.0.jar
│   │   original-bdspe-dm1-0.1.0.jar
│   │
│   ├───classes
│   │   └───fr
│   │       └───bdspe
│   │               Rdfssparql$Options.class
│   │               Rdfssparql.class
│   │
│   ├───generated-sources
│   │   └───annotations
│   ├───maven-archiver
│   │       pom.properties
│   │
│   ├───maven-status
│   │   └───maven-compiler-plugin
│   │       └───compile
│   │           └───default-compile
│   │                   createdFiles.lst
│   │                   inputFiles.lst
│   │
│   └───test-classes
└───tarql
        communes.rq
        eglises.rq
        gares.rq
        link-communes.rq
        link-departements.rq
        link-eglises.rq
        link-gares.rq
        link-regions.rq
```

### Racine

1) README.md contient les informations necéssaires à connaître avant d'explorer le projet.
2) pom.xml permet de setup Maven avec les dépendances.

## Répertoires
1) `data` contient les csv bruts extraits pour créer les données rdf. `preprocess.ipynb` aura servi à extraire uniquement les églises du csv principal des monuments.

2) `query` contient les requêtes principales en SPARQL. Il suffit de donner les .ttl nécessaires pour que les requêtes puissent s'exécuter.

3) `query_infer` contient les requêtes nécéssitant l'inférence pour bien tester l'ontologie.

4) `rdf` contient les différents .ttl, qui sont les données rdf, sous format turtle.

5) `rdfs` contient l'unique `ontologie.ttl` qui est le schéma rdfs.

6) `src` contient le fichier source en Java afin d'utiliser l'ontologie pour des requêtes grâce à l'API Jena.

7) `target` est le répertoire que Maven va construire. Il contient par exemple les .jar

8) `tarql` contient les scripts de construction de données .rq, indispensables pour que `tarql` puisse construire les données.

## Exécuter les tarql

```bash
tarql [--delimiter ";"] ['encoding "UTF-8'] "path/to/.rq" "path/to/.csv" [> output.ttl]
```
Exemple pour gares.rdf:
```bash
tarql --delimiter ";" --encoding "UTF-8" "tarql\gares.rq" "data\gares-de-voyageurs.csv" > gares.ttl
```
## Exécuter les sparql

En général, leurs commandes sont écrites à l'entête de chaque sparql. 

Le modèle de commande est celui-ci:
```bash
arq (--data=[path/to/one.ttl])+ --query=path/to/query.sparql
```

Voici un modèle : 
```bash
arq --data=rdf/communes.ttl --data=rdf/eglises.ttl --data=rdf/link-eglises.ttl --query=query/gares.sparql
```

## Recherche des correspondances (mapping) avec Wikidata (par exemple)

Ensuite pour chercher les liens entre Insee, UIC vers Wikidata par exemple:
Aller sur [l'endpoint Wikidata](https://query.wikidata.org). On nous donne plusieurs exemples, comme celle qui donne les chats. On peut donc facilement en déduire celles pour trouver les URI des communes, etc.

Pour trouver les bons wdt et wd, -ici pour une commune-, rechercher la page wikidata d'une commune quelconque, disons [Ambérieu-en-Bugey](https://www.wikidata.org/wiki/Q192166). En début de page, on peut trouver `instance of`. Et quand on met la souris dessus, on trouve `Property:P31`. On fait de même pour connaître l'URI `commune of France`, ici `Q484170`. Et pour chercher l'identifiant INSEE, regarder dans la section `Identifiers` et regarder la propriété `INSEE municipality code`, ici `P374`.

On obtient donc la reqête 
```sparql
SELECT ?insee ?wikidata
WHERE
{
  ?wikidata wdt:P31 wd:Q484170. # "La ressource wikidata est une commune de France"
  ?wikidata wdt:P374 ?insee. # La ressource wikidata possède un code INSEE qui est ?insee
}
```

On fait de même pour les gares:

```sparql
SELECT ?uic ?wikidata
WHERE {
  ?wikidata wdt:P722 ?uic .
  ?wikidata wdt:P17 wd:Q142 .   # pays = France
}
```
Et pour les églises:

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

## Recherche des correspondances avec d'autres indentifiants (GeoNames, etc.)

On ajoute juste une ligne pour contraindre l'URI wikidata d'avoir un URI GeoNames pour les communes, Clochers de France pour les églises, etc.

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

## Maven

Le code Java peut être exécuté avec [Maven](https://maven.apache.org/download.cgi)

Compiler et exécuter (Maven)

1) Compiler le projet (téléchargera les dépendances et construira un package contenant les jar):

```bash
mvn -q package
```
2) Exécuter avec Maven exec (préférable):

```bash
mvn exec:java -Dexec.mainClass=fr.bdspe.Rdfssparql -Dexec.args=--data rdf/communes.ttl --query tarql/communes.rq --format TTL
```

3) Ou exécuter grâce au jar produit par la compilation:

```bash
java -jar target/bdspe-dm1-0.1.0.jar --data data/communes-france-2025.ttl --query tarql/communes.rq --format TTL
```
