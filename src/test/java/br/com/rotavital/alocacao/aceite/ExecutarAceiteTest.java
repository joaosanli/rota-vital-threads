package br.com.rotavital.alocacao.aceite;

import org.junit.platform.suite.api.ConfigurationParameter;
import org.junit.platform.suite.api.IncludeEngines;
import org.junit.platform.suite.api.SelectClasspathResource;
import org.junit.platform.suite.api.Suite;

import static io.cucumber.junit.platform.engine.Constants.GLUE_PROPERTY_NAME;
import static io.cucumber.junit.platform.engine.Constants.PLUGIN_PROPERTY_NAME;

/** Executa os cenarios Gherkin de src/test/resources/features (roda no mvn test e na esteira). */
@Suite
@IncludeEngines("cucumber")
@SelectClasspathResource("features")
@ConfigurationParameter(key = GLUE_PROPERTY_NAME,
        value = "br.com.rotavital.alocacao.aceite,br.com.rotavital.requisicoes.aceite")
@ConfigurationParameter(key = PLUGIN_PROPERTY_NAME,
        value = "pretty, json:target/cucumber/cucumber.json, html:target/cucumber/cucumber.html")
public class ExecutarAceiteTest {
}
