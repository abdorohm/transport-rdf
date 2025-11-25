package fr.bdspe;
import org.apache.jena.rdf.model.*;
import org.apache.jena.reasoner.*;
import org.apache.jena.reasoner.rulesys.*;
import org.apache.jena.query.*;
import org.apache.jena.util.FileManager;
import java.io.*;

/**
 * Programme pour combiner interrogation SPARQL et inférence RDFS
 * Usage: java fr.bdspe.Rdfssparql --data <data.ttl> --schema <schema.ttl> --query <query.rq> [options]
 */
public class Rdfssparql {
    
    public static void main(String[] args) {
        try {
            // Parser les arguments
            Options options = parseArguments(args);
            
            // Afficher l'aide si demandé
            if (options.help) {
                printHelp();
                return;
            }
            
            // Valider les arguments obligatoires
            if (options.dataFile == null || options.queryFile == null) {
                System.err.println("Erreur: --data et --query sont obligatoires");
                printHelp();
                System.exit(1);
            }
            
            // 1. Charger le modèle de base (données RDF)
            Model baseModel = ModelFactory.createDefaultModel();
            System.err.println("Chargement des données depuis: " + options.dataFile);
            baseModel.read(options.dataFile);
            System.err.println("  -> " + baseModel.size() + " triplets chargés");
            
            // 2. Charger le schéma RDFS (si fourni)
            Model schemaModel = ModelFactory.createDefaultModel();
            if (options.schemaFile != null) {
                System.err.println("Chargement du schéma depuis: " + options.schemaFile);
                schemaModel.read(options.schemaFile);
                System.err.println("  -> " + schemaModel.size() + " triplets de schéma chargés");
            }
            
            // 3. Créer le modèle avec inférence
            InfModel infModel = createInfModel(baseModel, schemaModel, options.reasonerType);
            System.err.println("Modèle inféré créé avec reasoner: " + options.reasonerType);
            System.err.println("  -> " + infModel.size() + " triplets au total (base + inférés)");
            
            // 4. Si option --newfacts, créer un modèle avec seulement les nouveaux triplets
            Model queryModel = infModel;
            if (options.newFactsOnly) {
                System.err.println("Option --newfacts activée: extraction des nouveaux triplets");
                queryModel = extractNewFacts(baseModel, schemaModel, infModel);
                System.err.println("  -> " + queryModel.size() + " nouveaux triplets dérivés");
            }
            
            // 5. Charger et exécuter la requête SPARQL
            String queryString = loadQueryFromFile(options.queryFile);
            System.err.println("Exécution de la requête SPARQL...\n");
            
            executeQuery(queryString, queryModel, options);
            
        } catch (Exception e) {
            System.err.println("Erreur: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }
    
    /**
     * Crée un modèle avec inférence selon le type de reasoner demandé
     */
    private static InfModel createInfModel(Model data, Model schema, String reasonerType) {
        Reasoner reasoner;
        
        switch (reasonerType.toLowerCase()) {
            case "full":
                reasoner = ReasonerRegistry.getRDFSReasoner();
                break;
            case "simple":
                reasoner = ReasonerRegistry.getRDFSSimpleReasoner();
                break;
            case "none":
                // Pas d'inférence, retourner un modèle simple
                return ModelFactory.createInfModel(ReasonerRegistry.getRDFSSimpleReasoner(), data);
            case "default":
            default:
                reasoner = ReasonerRegistry.getRDFSReasoner();
                break;
        }
        
        // Lier le schéma au reasoner si fourni
        if (!schema.isEmpty()) {
            reasoner = reasoner.bindSchema(schema);
        }
        
        // Créer le modèle inféré
        return ModelFactory.createInfModel(reasoner, data);
    }
    
    /**
     * Extrait uniquement les nouveaux triplets dérivés (pas dans la base ni le schéma)
     */
    private static Model extractNewFacts(Model base, Model schema, InfModel infModel) {
        Model newFacts = ModelFactory.createDefaultModel();
        
        StmtIterator iter = infModel.listStatements();
        while (iter.hasNext()) {
            Statement stmt = iter.nextStatement();
            
            // Exclure les triplets de la base et du schéma
            if (!base.contains(stmt) && !schema.contains(stmt)) {
                newFacts.add(stmt);
            }
        }
        
        return newFacts;
    }
    
    /**
     * Charge une requête SPARQL depuis un fichier
     */
    private static String loadQueryFromFile(String filename) throws IOException {
        BufferedReader reader = new BufferedReader(new FileReader(filename));
        StringBuilder sb = new StringBuilder();
        String line;
        
        while ((line = reader.readLine()) != null) {
            sb.append(line).append("\n");
        }
        reader.close();
        
        return sb.toString();
    }
    
    /**
     * Exécute une requête SPARQL et affiche les résultats
     */
    private static void executeQuery(String queryString, Model model, Options options) {
        Query query = QueryFactory.create(queryString);
        
        try (QueryExecution qexec = QueryExecutionFactory.create(query, model)) {
            
            if (query.isSelectType()) {
                executeSelectQuery(qexec, options);
            } else if (query.isConstructType()) {
                executeConstructQuery(qexec, options);
            } else if (query.isAskType()) {
                executeAskQuery(qexec);
            } else if (query.isDescribeType()) {
                executeDescribeQuery(qexec, options);
            } else {
                System.err.println("Type de requête non supporté");
            }
        }
    }
    
    /**
     * Exécute une requête SELECT
     */
    private static void executeSelectQuery(QueryExecution qexec, Options options) {
        ResultSet results = qexec.execSelect();
        
        if (options.outputFormat.equalsIgnoreCase("json")) {
            ResultSetFormatter.outputAsJSON(System.out, results);
        } else if (options.outputFormat.equalsIgnoreCase("xml")) {
            ResultSetFormatter.outputAsXML(System.out, results);
        } else if (options.outputFormat.equalsIgnoreCase("csv")) {
            ResultSetFormatter.outputAsCSV(System.out, results);
        } else {
            // Format texte par défaut
            ResultSetFormatter.out(System.out, results);
        }
    }
    
    /**
     * Exécute une requête CONSTRUCT
     */
    private static void executeConstructQuery(QueryExecution qexec, Options options) {
        Model resultModel = qexec.execConstruct();
        
        String format = options.outputFormat.toUpperCase();
        if (format.equals("TTL")) format = "TURTLE";
        if (format.equals("N3")) format = "N3";
        if (format.equals("NT")) format = "N-TRIPLES";
        if (format.equals("RDF/XML")) format = "RDF/XML-ABBREV";
        
        resultModel.write(System.out, format);
    }
    
    /**
     * Exécute une requête ASK
     */
    private static void executeAskQuery(QueryExecution qexec) {
        boolean result = qexec.execAsk();
        System.out.println(result ? "true" : "false");
    }
    
    /**
     * Exécute une requête DESCRIBE
     */
    private static void executeDescribeQuery(QueryExecution qexec, Options options) {
        Model resultModel = qexec.execDescribe();
        resultModel.write(System.out, options.outputFormat.toUpperCase());
    }
    
    /**
     * Parse les arguments en ligne de commande
     */
    private static Options parseArguments(String[] args) {
        Options options = new Options();
        
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--data":
                case "-d":
                    options.dataFile = args[++i];
                    break;
                case "--schema":
                case "-s":
                    options.schemaFile = args[++i];
                    break;
                case "--query":
                case "-q":
                    options.queryFile = args[++i];
                    break;
                case "--reasoner":
                case "-r":
                    options.reasonerType = args[++i];
                    break;
                case "--format":
                case "-f":
                    options.outputFormat = args[++i];
                    break;
                case "--newfacts":
                    options.newFactsOnly = true;
                    break;
                case "--help":
                case "-h":
                    options.help = true;
                    break;
                default:
                    System.err.println("Option inconnue: " + args[i]);
                    break;
            }
        }
        
        return options;
    }
    
    /**
     * Affiche l'aide
     */
    private static void printHelp() {
        System.out.println("Usage: java fr.bdspe.Rdfssparql [OPTIONS]");
        System.out.println();
        System.out.println("Options obligatoires:");
        System.out.println("  --data, -d <file>      Fichier contenant les données RDF");
        System.out.println("  --query, -q <file>     Fichier contenant la requête SPARQL");
        System.out.println();
        System.out.println("Options facultatives:");
        System.out.println("  --schema, -s <file>    Fichier contenant le schéma RDFS");
        System.out.println("  --reasoner, -r <type>  Type de reasoner RDFS:");
        System.out.println("                           full    - RDFS complet");
        System.out.println("                           default - RDFS par défaut (recommandé)");
        System.out.println("                           simple  - RDFS simplifié");
        System.out.println("                           none    - Pas d'inférence");
        System.out.println("                         Défaut: default");
        System.out.println("  --format, -f <format>  Format de sortie pour CONSTRUCT:");
        System.out.println("                           TURTLE (défaut), RDF/XML, N-TRIPLES, JSON-LD");
        System.out.println("                         Pour SELECT: text (défaut), json, xml, csv");
        System.out.println("  --newfacts             Évalue la requête uniquement sur les triplets dérivés");
        System.out.println("  --help, -h             Affiche cette aide");
        System.out.println();
        System.out.println("Exemples:");
        System.out.println("  java fr.bdspe.Rdfssparql --data data.ttl --schema schema.ttl --query query.rq");
        System.out.println("  java fr.bdspe.Rdfssparql -d data.ttl -s schema.ttl -q query.rq --reasoner full");
        System.out.println("  java fr.bdspe.Rdfssparql -d data.ttl -s schema.ttl -q query.rq --newfacts");
    }
    
    /**
     * Classe pour stocker les options
     */
    static class Options {
        String dataFile = null;
        String schemaFile = null;
        String queryFile = null;
        String reasonerType = "default";
        String outputFormat = "TURTLE";
        boolean newFactsOnly = false;
        boolean help = false;
    }
}
