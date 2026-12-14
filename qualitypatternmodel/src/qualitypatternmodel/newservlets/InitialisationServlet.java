package qualitypatternmodel.newservlets;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.Map;
import java.util.stream.Stream;

import org.eclipse.emf.ecore.EPackage;
import org.json.JSONException;
import org.json.JSONObject;

import jakarta.servlet.ServletConfig;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import qualitypatternmodel.adaptionneo4j.Adaptionneo4jPackage;
import qualitypatternmodel.adaptionrdf.AdaptionrdfPackage;
import qualitypatternmodel.adaptionxml.AdaptionxmlPackage;
import qualitypatternmodel.exceptions.FailedServletCallException;
import qualitypatternmodel.exceptions.InvalidityException;
import qualitypatternmodel.exceptions.MissingPatternContainerException;
import qualitypatternmodel.exceptions.OperatorCycleException;
import qualitypatternmodel.graphstructure.GraphstructurePackage;
import qualitypatternmodel.javaoperators.JavaoperatorsPackage;
import qualitypatternmodel.javaqueryoutput.JavaqueryoutputPackage;
import qualitypatternmodel.newservlets.initialisation.PatternBundle;
import qualitypatternmodel.newservlets.initialisation.PatternCollection;
import qualitypatternmodel.operators.OperatorsPackage;
import qualitypatternmodel.parameters.ParametersPackage;
import qualitypatternmodel.patternstructure.AbstractionLevel;
import qualitypatternmodel.patternstructure.CompletePattern;
import qualitypatternmodel.patternstructure.PatternstructurePackage;
import qualitypatternmodel.textrepresentation.TextrepresentationPackage;
import qualitypatternmodel.textrepresentation.impl.PatternTextImpl;
import qualitypatternmodel.utility.Constants;
import qualitypatternmodel.utility.ConstantsJSON;

@SuppressWarnings("serial")
public class InitialisationServlet extends QPMHttpServlet {

	@Override
	protected String getAllowedRole() {
		return ServletConstants.ROLE_ALL;
	}

	@Override
	public void init(ServletConfig config) throws ServletException {
		super.init(config);
		initialisation(getServletContext());
	}

	@Override
	public void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
		String path = request.getPathInfo();
		Map<String, String[]> params = request.getParameterMap();
//		int  callId = ServletUtilities.logCall("GET", this.getClass().getName(), path, params);
		try {
			JSONObject result = applyGet(path, params);
			putResponseUnlogged(response, result, HttpServletResponse.SC_OK);
		}
		catch (Exception e) {
//			ServletUtilities.putResponseError(response, callId, e);
			putResponseError(response, -1, e);
		}
	}

//	@Override
//	public void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
//		doGet(request, response);
//	}
//
//	@Override
//	public void doPut(HttpServletRequest request, HttpServletResponse response) throws IOException {
//		doGet(request, response);
//	}
//
//	@Override
//	public void doDelete(HttpServletRequest request, HttpServletResponse response) throws IOException {
//		doGet(request, response);
//	}

	public static void initialisation(ServletContext scon) throws ServletException {
		ServletUtilities.reset();
		
//		ENVIRONMENTAL VARIABLES

//	      SHARED_VOLUME: /shared
		String files = System.getenv(ServletConstants.ENV_FILE_VOLUME);
		if (files != null && checkDirectoryAccess(files))
			ServletConstants.FILE_VOLUME = files;
		else 
			ServletConstants.FILE_VOLUME = scon.getRealPath(ServletConstants.FILE_VOLUME_DEFAULT);

//	      TEMPLATE_VOLUME: /templates
		String templates = System.getenv(ServletConstants.ENV_PATTERN_VOLUME);
		if (templates != null && checkDirectoryAccess(templates)) {
			ServletConstants.PATTERN_VOLUME = templates;
			ServletConstants.CONSTRAINT_UPLOAD_FOLDER = templates + "/uploads";
		}	
		else {
			ServletConstants.PATTERN_VOLUME = scon.getRealPath(ServletConstants.PATTERN_VOLUME_DEFAULT);
			ServletConstants.CONSTRAINT_UPLOAD_FOLDER = scon.getRealPath(ServletConstants.PATTERN_VOLUME_DEFAULT) + "/uploads";
		}

//	      LOGFILE: qpm-logfile.log
		String logfile = System.getenv(ServletConstants.ENV_LOGFILE);
		if (logfile != null && ensureFileDirectoryAccess(logfile))
			ServletConstants.LOGFILE = logfile;
		else 
			ServletConstants.LOGFILE = scon.getRealPath(ServletConstants.LOGFILE_DEFAULT);

		System.out.println("Files can be found at " + ServletConstants.PATTERN_VOLUME);
		ServletUtilities.log("Initializing ...");
		ServletUtilities.log("Environmental Variable FILE_VOLUME:               " + ServletConstants.FILE_VOLUME);
		ServletUtilities.log("Environmental Variable PATTERN_VOLUME:            " + ServletConstants.PATTERN_VOLUME);
		ServletUtilities.log("Environmental Variable LOGFILE:                   " + ServletConstants.LOGFILE);


//	      ROLE: /shared/uploads
		String role = System.getenv(ServletConstants.ENV_ROLE);
		if (role != null && ServletConstants.ROLE_VALUES.contains(role))
			ServletConstants.ROLE = role;
		else 
			ServletConstants.UPLOAD_FOLDER = scon.getRealPath(ServletConstants.UPLOAD_FOLDER_DEFAULT);
		ServletUtilities.log("Environmental Variable ROLE:                      " + ServletConstants.ROLE);

//	      UPLOAD_FOLDER: /shared/uploads
		String upload = System.getenv(ServletConstants.ENV_UPLOAD_FOLDER);
		if (upload != null)
//		if (upload != null && ensureDirectoryAccess(upload))
			ServletConstants.UPLOAD_FOLDER = upload;
		else 
			ServletConstants.UPLOAD_FOLDER = scon.getRealPath(ServletConstants.UPLOAD_FOLDER_DEFAULT);
		ServletUtilities.log("Environmental Variable UPLOAD_FOLDER:             " + ServletConstants.UPLOAD_FOLDER);

//	      VARIANTS_FOLDER: /templates/variants
		String variants = System.getenv(ServletConstants.ENV_VARIANTS_FOLDER);
		if (variants != null) // && ensureDirectoryAccess(variants))
			ServletConstants.VARIANTS_FOLDER = variants;
		else 
			ServletConstants.VARIANTS_FOLDER = scon.getRealPath(ServletConstants.VARIANTS_FOLDER_DEFAULT);
		ServletUtilities.log("Environmental Variable VARIANTS_FOLDER:           " + ServletConstants.VARIANTS_FOLDER);

//	      VALUE_AS_JSON: true
		String value_as_json = System.getenv(ServletConstants.ENV_VALUE_AS_JSON);
		if (value_as_json != null) {
			ServletConstants.VALUE_AS_JSON = value_as_json.equals("true");
			ServletUtilities.log("Environmental Variable VALUE_AS_JSON:             " + ServletConstants.VALUE_AS_JSON);
		}

//	      TEMPLATE_INFO_FILE: /templates/template_info.json
		String template_info = System.getenv(ServletConstants.ENV_TEMPLATE_INFO_FILE);
		if (template_info != null && ensureFileReadAccess(template_info))
			ServletConstants.TEMPLATE_INFO_FILE = template_info;
		else 
			ServletConstants.TEMPLATE_INFO_FILE = scon.getRealPath(ServletConstants.TEMPLATE_INFO_FILE_DEFAULT);
		ServletUtilities.log("Environmental Variable TEMPLATE_INFO_FILE:        " + ServletConstants.TEMPLATE_INFO_FILE);

//	      TEMPLATE_MAP_FILE: /templates/template_map.json
		String template_map = System.getenv(ServletConstants.ENV_TEMPLATE_MAP_FILE);
		if (template_map != null && ensureFileReadAccess(template_map))
			ServletConstants.TEMPLATE_MAP_FILE = template_map;
		else 
			ServletConstants.TEMPLATE_MAP_FILE = scon.getRealPath(ServletConstants.TEMPLATE_MAP_FILE_DEFAULT);
		ServletUtilities.log("Environmental Variable TEMPLATE_MAP_FILE:         " + ServletConstants.TEMPLATE_MAP_FILE);

//	      SAVEFILE: savefile.txt
		String savefile = System.getenv(ServletConstants.ENV_SAVEFILE);
		if (savefile != null && ensureFileDirectoryAccess(savefile))
			ServletConstants.SAVEFILE = savefile;
		else 
			ServletConstants.SAVEFILE = scon.getRealPath(ServletConstants.SAVEFILE_DEFAULT);
		ServletUtilities.log("Environmental Variable SAVEFILE:                  " + ServletConstants.SAVEFILE);

//	      COUNTFILE: countfile.txt
		String countfile = System.getenv(ServletConstants.ENV_COUNTFILE);
		if (countfile != null && ensureFileDirectoryAccess(countfile))
			ServletConstants.COUNTFILE = countfile;
		else 
			ServletConstants.COUNTFILE = scon.getRealPath(ServletConstants.COUNTFILE_DEFAULT);
		ServletUtilities.log("Environmental Variable COUNTFILE:                 " + ServletConstants.COUNTFILE);

//	      DATAMODELSFILE: null
		String datamodelsfile = System.getenv(ServletConstants.ENV_DATAMODELSFILE);
		if (datamodelsfile != null)
//		if (datamodelsfile != null && ensureFileDirectoryAccess(datamodelsfile))
			ServletConstants.DATAMODELSFILE = datamodelsfile;
		ServletUtilities.log("Environmental Variable DATAMODELSFILE:            " + ServletConstants.DATAMODELSFILE);

//	      FILL_VALUES: false
		String values = System.getenv(ServletConstants.ENV_FILL_VALUES);
		if (values != null) {
			ServletConstants.FILL_VALUES = values.equals("true");
			ServletUtilities.log("Environmental Variable FILL_VALUES:               " + ServletConstants.FILL_VALUES);
		}

//		 VARIANTS_TYPE_CONSTRAINT: true
		String constraint_variants = System.getenv(ServletConstants.ENV_VARIANTS_TYPE_CONSTRAINT);
		if (constraint_variants != null) {
			ServletConstants.VARIANTS_TYPE_CONSTRAINT = constraint_variants.equals("true");
			ServletUtilities.log("Environmental Variable VARIANTS_TYPE_CONSTRAINT:  " + ServletConstants.VARIANTS_TYPE_CONSTRAINT);
		}

//		 VARIANTS_TYPE_ANTIPATTERN: false
		String antipattern_variants = System.getenv(ServletConstants.ENV_VARIANTS_TYPE_ANTIPATTERN);
		if (antipattern_variants != null) {
			ServletConstants.VARIANTS_TYPE_ANTIPATTERN = antipattern_variants.equals("true");
			ServletUtilities.log("Environmental Variable VARIANTS_TYPE_ANTIPATTERN: " + ServletConstants.VARIANTS_TYPE_ANTIPATTERN);
		}

//	      OLD_VARIANTS: false
		String old_variants = System.getenv(ServletConstants.ENV_OLD_VARIANTS);
		if (old_variants != null) {
			ServletConstants.OLD_VARIANTS = old_variants.equals("true");
			ServletUtilities.log("Environmental Variable OLD_VARIANTS:              " + ServletConstants.OLD_VARIANTS);
		}

//	      OVERRIDE_VARIANTS: true
		String override = System.getenv(ServletConstants.ENV_OVERRIDE_VARIANTS);
		if (override != null) {
			ServletConstants.OVERRIDE_VARIANTS = override.equals("true");
			ServletUtilities.log("Environmental Variable OVERRIDE_VARIANTS:         " + ServletConstants.OVERRIDE_VARIANTS);
		}

//	      GENERATE_GENERIC: false
		String generate_generic = System.getenv(ServletConstants.ENV_GENERATE_GENERIC);
		if (generate_generic != null) {
			ServletConstants.GENERATE_GENERIC = generate_generic.equals("true");
			ServletUtilities.log("Environmental Variable GENERATE_GENERIC:          " + ServletConstants.GENERATE_GENERIC);
		}

//	      LOGDAYS: 7
		String logdays = System.getenv(ServletConstants.ENV_LOGDAYS);
		if (logdays != null)
		    try {
		        ServletConstants.LOGDAYS = Integer.parseInt(logdays);
				ServletUtilities.log("Environmental Variable LOGDAYS:               " + ServletConstants.LOGDAYS);
		    } catch (NumberFormatException ignored) {}

//	      LOGDATEFORMAT: yyyy-MM-dd
		String logdateformat = System.getenv(ServletConstants.ENV_LOGDATEFORMAT);
		if (logdateformat != null && !logdateformat.isBlank()) {
			try {
				DateTimeFormatter.ofPattern(logdateformat);
				ServletConstants.LOGDATEFORMAT = logdateformat;
				ServletUtilities.log("Environmental Variable LOGDATEFORMAT:         " + ServletConstants.LOGDATEFORMAT);
			} catch (Exception e) {}
		}


//	      SNIPPET_ATTRIBUTE: "attribute"
		String snippet_attribute = System.getenv(ServletConstants.ENV_SNIPPET_ATTRIBUTE);
		if ("attribute".equals(snippet_attribute) || "parent".equals(snippet_attribute) || "value".equals(snippet_attribute)) {
			ServletConstants.SNIPPET_ATTRIBUTE = snippet_attribute;
			ServletUtilities.log("Environmental Variable SNIPPET_ATTRIBUTE:         " + ServletConstants.SNIPPET_ATTRIBUTE);
		}

//	      SNIPPET_PARENTOFTEXT: true
		String snippet_parentoftext = System.getenv(ServletConstants.ENV_SNIPPET_PARENTOFTEXT);
		if (snippet_parentoftext != null) {
			ServletConstants.SNIPPET_PARENTOFTEXT = snippet_parentoftext.equals("true");
			ServletUtilities.log("Environmental Variable SNIPPET_PARENTOFTEXT:      " + ServletConstants.SNIPPET_PARENTOFTEXT);
		}

//	      SNIPPET_REMOVENAMESPACE: true
		String snippet_removenamespace = System.getenv(ServletConstants.ENV_SNIPPET_REMOVENAMESPACE);		
		if (snippet_removenamespace != null) {
			ServletConstants.SNIPPET_REMOVENAMESPACE = snippet_removenamespace.equals("true");
			ServletUtilities.log("Environmental Variable SNIPPET_REMOVENAMESPACE:   " + ServletConstants.SNIPPET_REMOVENAMESPACE);
		}




		try {
			InputStream stream = Thread.currentThread()
				    .getContextClassLoader()
				    .getResourceAsStream("model/qualitypatternmodel.ecore");
	        if (stream == null) {
	        	ServletUtilities.log("⚠️ Could not find model/qualitypatternmodel.ecore on classpath.");
	        }
		} catch (Exception e) {
			ServletUtilities.logError(e);
		}
		
		checkLoadedDependencies();
		initializeEMF();
		
//		TEMPLATE INITIALISATION

		try {
			if (ServletConstants.GENERATE_GENERIC) {
				String genericfolder = ServletConstants.PATTERN_VOLUME + "/" + ServletConstants.GENERICFOLDER;
				for (CompletePattern pattern: PatternCollection.getGenericPatterns()) {
					String id = pattern.getPatternId();
					if (ServletConstants.OVERRIDE_VARIANTS || !fileExists(genericfolder, id)) {
						pattern.isValid(AbstractionLevel.GENERIC);
						ServletUtilities.saveGeneric(id, pattern);
					}
				}
				ServletUtilities.log("generic Patterns created: " + genericfolder);
			}
		} catch (IOException e) {
			ServletUtilities.logError(e);
			new ServletException("Unable to save files.");
		} catch (InvalidityException e) {
			ServletUtilities.logError(e);
			throw new ServletException("Invalid pattern: " + e.getMessage(), e);
		} catch (OperatorCycleException e) {
			ServletUtilities.logError(e);
			throw new ServletException("Invalid pattern (operator cycle): " + e.getMessage());
		} catch (MissingPatternContainerException e) {
			ServletUtilities.logError(e);
			throw new ServletException("Invalid pattern (missing container): " + e.getMessage());
		} catch (Exception e) {
			ServletUtilities.logError(e);
			throw new ServletException("Unexpected Error: " + e.getMessage(), e);
		}

		try {
			String xmlfolder = ServletConstants.PATTERN_VOLUME + "/" + Constants.XML + "/" + ServletConstants.TEMPLATEFOLDER;
			ServletUtilities.log("XML Patterns creation started to :     " + xmlfolder);
			for (PatternBundle patternbundle: PatternCollection.getXmlPatternBundles()) {
				patternbundle.exportTemplate();
			}
			ServletUtilities.log("XML Patterns created:     " + xmlfolder);
		} catch (Exception e) {
			ServletUtilities.logError(e);
		}

		try {
			String rdffolder = ServletConstants.PATTERN_VOLUME + "/" + Constants.RDF + "/" + ServletConstants.TEMPLATEFOLDER;
			ServletUtilities.log("RDF Patterns creation started to :     " + rdffolder);
			for (PatternBundle patternbundle: PatternCollection.getRdfPatternBundles()) {
				patternbundle.exportTemplate();
			}
			ServletUtilities.log("RDF Patterns created:     " + rdffolder);
		} catch (Exception e) {
			ServletUtilities.logError(e);
		}

		try {
			String neofolder = ServletConstants.PATTERN_VOLUME + "/" + Constants.NEO4J + "/" + ServletConstants.TEMPLATEFOLDER;
			ServletUtilities.log("NEO4J Patterns creation started to :     " + neofolder);
			for (PatternBundle patternbundle: PatternCollection.getNeoPatternBundles()) {
				patternbundle.exportTemplate();
			}
			ServletUtilities.log("NEO4J Patterns created:   " + neofolder);
		} catch (Exception e) {
			ServletUtilities.logError(e);
		}
		
//		CONSTRAINT RESET
		
		checkConstraintVersions();

//		VARIANT INITIALISATION
		initializeVariants();
	}

	// delete folders of precompiled if old version
	public static void checkConstraintVersions() {
		for (int i = 0; i<Constants.TECHS.size(); i++) {
			String tech = Constants.TECHS.get(i); 
			// constraint json
			if (!checkConstraintVersion(Constants.VERSIONS_CONSTRAINTS_NAMES.get(i), Constants.VERSIONS_CONSTRAINTS.get(i))) {
				clearFolder(ServletConstants.constraintPatternFolderPath(tech));	
			}
			// query json
			if (!checkConstraintVersion(Constants.VERSIONS_QUERIES_NAMES.get(i), Constants.VERSIONS_QUERIES.get(i))) {
				clearFolder(ServletConstants.constraintQueryFolderPath(tech));
			}
		}
	}

	private static void clearFolder(String folder) {
	    Path root = Paths.get(folder);
	    if (!Files.isDirectory(root)) return;
	    
		System.out.println("Clearing folder: " + folder);
	    try (Stream<Path> walk = Files.walk(root)) {
	        walk.sorted(Comparator.reverseOrder())   // children before parents
	            .filter(p -> !p.equals(root))        // keep the folder itself
	            .forEach(p -> {
	            	try {
						Files.delete(p);
					} catch (IOException e) {
						e.printStackTrace();
				    	ServletUtilities.logError(e);
					}
	            });
	    } catch (IOException e) {
			e.printStackTrace();
	    	ServletUtilities.logError(e);
		}
	}

	private static boolean checkConstraintVersion(String name, int version){
		try {
			int old = ServletUtilities.getNumber(ServletConstants.SAVEFILE, name, "version");
			if (old != version)
				ServletUtilities.setNumber(ServletConstants.SAVEFILE, name, version, "version");
			return (old == version);
		} catch (Exception e) {
			try {
				ServletUtilities.setNumber(ServletConstants.SAVEFILE, name, version, "version");
			} catch (Exception e2) {}
			return false;
		}
	}

	private static boolean ensureFileDirectoryAccess(String filePath) {
	    Path parent = Paths.get(filePath).getParent();
	    if (parent == null)
	        return false;
	    return ensureDirectoryAccess(parent.toString());
	}

	private static boolean ensureFileReadAccess(String filePath) {
	    Path path = Paths.get(filePath);
	    return Files.exists(path)
	        && Files.isRegularFile(path)
	        && Files.isReadable(path);
	}

	private static boolean ensureDirectoryAccess(String directoryPath) {
	    Path path = Paths.get(directoryPath);
	    try {
	    	Files.createDirectories(path);
            return Files.isDirectory(path)
                && Files.isReadable(path)
                && Files.isWritable(path);
	    } catch (Exception e) {
	        return false;
	    }
	}

	private static boolean checkDirectoryAccess(String directoryPath) {
	    try {
	        Path path = Paths.get(directoryPath);
	        return Files.isDirectory(path)
	            && Files.isReadable(path)
	            && Files.isWritable(path);
	    } catch (Exception e) {
	        return false;
	    }
	}

	private static void initializeVariants() {
		if (ServletConstants.VALUE_AS_JSON && ServletConstants.VARIANTS_FOLDER != null && !ServletConstants.VARIANTS_FOLDER.equals("")){
			ServletUtilities.log("Initializing Variants in " + ServletConstants.VARIANTS_FOLDER);
			initializeVariants(ServletConstants.VARIANTS_FOLDER);
		}
        else {
          ServletUtilities.log("No Variants initialized, because VALUE_AS_JSON is false or VARIANTS_FOLDER is not set.");
        }
	}

	private static void initializeVariants(String variantsFolder) {
		ArrayList<File> jsonFiles = getAllJSONFilesInFolder(new File(variantsFolder));
		ServletUtilities.log("Found " + jsonFiles.size() + " JSON files to specify variants in: " + variantsFolder);
		for (File file: jsonFiles) {
			String path = file.getAbsolutePath();
			try {
				JSONObject json = readJsonFromFile(file);
				initializeVariant(json, path);
			} catch (IOException e) {
				ServletUtilities.logError(new InvalidityException("Invalid JSON File on " + path + ": " + e.getMessage(), e), 2);
			} catch (JSONException e) {
				ServletUtilities.logError(new InvalidityException("Invalid JSON Format of File " + path + ": " + e.getMessage(), e), 2);
			} catch (Exception e) {
				ServletUtilities.logError(new InvalidityException("Specified Variant of File " + path + " is invalid: " + e.getMessage(), e), 2);
			}
		}
	}
	
	private static void initializeVariant(JSONObject json, String path) throws IOException, JSONException, InvalidityException {
		String templateID = json.getString(ConstantsJSON.TEMPLATE);
		String technology = json.getString(ConstantsJSON.LANGUAGE);
		String name = json.getString(ConstantsJSON.NAME);

		try {
			CompletePattern template = ServletUtilities.loadTemplate(technology, templateID);
			new PatternTextImpl(template, json);
			ServletUtilities.saveTemplate(technology, templateID, template);
		} catch (Exception e) {
			ServletUtilities.logError(new InvalidityException("Invalid variant " + templateID + "_" + name, e));
		}
	}

	private static boolean fileExists(String folder, String id) {
		String filepath = folder + "/" + id + "." + Constants.EXTENSION;
		File file = new File(filepath);
	    return file.exists();
	}

	public static ArrayList<File> getAllJSONFilesInFolder(File directory){
		ArrayList<File> files = new ArrayList<File>();
		File[] filearray = directory.listFiles();
		if (filearray != null)
			for (File file: filearray) {
				if (file.isDirectory())
					files.addAll(getAllJSONFilesInFolder(file));
				else {
					if (file.isFile() && file.getName().toLowerCase().endsWith(".json")) {					
						files.add(file);
					}
				}
			}
		return files;
	}
	
	public static JSONObject readJsonFromFile(File file) throws IOException {
        String content = new String(Files.readAllBytes(file.toPath()));
        return new JSONObject(content);
    }
	
	public static void checkLoadedDependencies() {
		String[][] dependencies = {
			    {"metadata-qa-api", "de.gwdg.metadataqa.api.util.Converter"},
			    {"jakarta.servlet-api", "jakarta.servlet.http.HttpServlet"},
			    {"org.eclipse.emf.common", "org.eclipse.emf.common.util.URI"},
			    {"org.eclipse.emf.ecore", "org.eclipse.emf.ecore.EObject"},
			    {"org.eclipse.emf.ecore.xmi", "org.eclipse.emf.ecore.xmi.impl.XMIResourceImpl"},
			    {"json", "org.json.JSONObject"},
			    {"basex", "org.basex.BaseX"},
			    {"junit", "org.junit.Assert"},
			    {"junit-jupiter", "org.junit.jupiter.api.Test"},
			    {"reactive-streams", "org.reactivestreams.Publisher"},
			    {"org.everit.json.schema", "org.everit.json.schema.Schema"},
			    {"neo4j-java-driver", "org.neo4j.driver.Driver"},
			    {"mockito-core", "org.mockito.Mockito"},
			    {"commons-io", "org.apache.commons.io.FileUtils"},
			    {"byte-buddy", "net.bytebuddy.ByteBuddy"},
			    {"byte-buddy-agent", "net.bytebuddy.agent.ByteBuddyAgent"},
			    {"objenesis", "org.objenesis.ObjenesisStd"},
			    {"json-path", "com.jayway.jsonpath.JsonPath"},
			    {"jackson-core", "com.fasterxml.jackson.core.JsonFactory"},
			    {"ws-commons-util", "org.apache.ws.commons.util.NamespaceContextImpl"},
			    {"commons-lang3", "org.apache.commons.lang3.StringUtils"},
			    {"jackson-databind", "com.fasterxml.jackson.databind.ObjectMapper"},
			    {"jackson-dataformat-yaml", "com.fasterxml.jackson.dataformat.yaml.YAMLFactory"},
			    {"jackson-annotations", "com.fasterxml.jackson.annotation.JsonProperty"},
			    {"snakeyaml", "org.yaml.snakeyaml.Yaml"},
			    {"junit-platform-suite-api", "org.junit.platform.suite.api.SelectClasses"}
			};
		for (String[] dep : dependencies) {
            String artifact = dep[0];
            String className = dep[1];
            try {
                Class.forName(className);
            } catch (ClassNotFoundException e) {
                ServletUtilities.log("❌ " + artifact + ": NOT found (" + className + ")");
            }
        }
	}


	@Override
	public JSONObject applyGet(String path, Map<String, String[]> params) throws FailedServletCallException {
		if (path == null || path.equals("") || path.equals("/") || path.equals("/status") || path.equals("/health")) {
			String version = System.getenv("MAVEN_VERSION");
			version = (version != null) ? version : "dev";
			JSONObject result = new JSONObject();
			result.put("title", "Quality Pattern Model API");
			result.put("version", version);
			result.put("status", "ok");
			result.put("repository", "https://github.com/Project-KONDA/pattern-based-quality-analysis");
			result.put("docs", "https://github.com/Project-KONDA/pattern-based-quality-analysis/blob/master/qualitypatternmodel/openapi.yaml");
			result.put("timestamp", new Timestamp(new Date().getTime()).toString());
			return result;
		}
		else {
			throw new FailedServletCallException("invalid URL");
		}
	}

	static void initializeEMF() {
        try {
			ServletUtilities.log("EMF Classes initializing");
			PatternstructurePackage.eINSTANCE.eClass();
			EPackage.Registry.INSTANCE.put(PatternstructurePackage.eNS_URI, PatternstructurePackage.eINSTANCE);
		
			GraphstructurePackage.eINSTANCE.eClass();
			EPackage.Registry.INSTANCE.put(GraphstructurePackage.eNS_URI, GraphstructurePackage.eINSTANCE);
			OperatorsPackage.eINSTANCE.eClass();
			EPackage.Registry.INSTANCE.put(OperatorsPackage.eNS_URI, OperatorsPackage.eINSTANCE);		
			ParametersPackage.eINSTANCE.eClass();
			EPackage.Registry.INSTANCE.put(ParametersPackage.eNS_URI, ParametersPackage.eINSTANCE);
			
			TextrepresentationPackage.eINSTANCE.eClass();
			EPackage.Registry.INSTANCE.put(TextrepresentationPackage.eNS_URI, TextrepresentationPackage.eINSTANCE);
			
			AdaptionxmlPackage.eINSTANCE.eClass();
			EPackage.Registry.INSTANCE.put(AdaptionxmlPackage.eNS_URI, AdaptionxmlPackage.eINSTANCE);
			AdaptionrdfPackage.eINSTANCE.eClass();
			EPackage.Registry.INSTANCE.put(AdaptionrdfPackage.eNS_URI, AdaptionrdfPackage.eINSTANCE);
			Adaptionneo4jPackage.eINSTANCE.eClass();
			EPackage.Registry.INSTANCE.put(Adaptionneo4jPackage.eNS_URI, Adaptionneo4jPackage.eINSTANCE);
	
			JavaoperatorsPackage.eINSTANCE.eClass();
			EPackage.Registry.INSTANCE.put(OperatorsPackage.eNS_URI, OperatorsPackage.eINSTANCE);
			JavaqueryoutputPackage.eINSTANCE.eClass();
			EPackage.Registry.INSTANCE.put(JavaqueryoutputPackage.eNS_URI, JavaqueryoutputPackage.eINSTANCE);
			
			ServletUtilities.log("EMF Classes initialized");
        } catch (Throwable t) {
        	ServletUtilities.logError(t);
        }
	}
}
