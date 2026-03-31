package com.custom.rest.api;

import java.util.HashMap;
import java.util.Map;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import sailpoint.api.SailPointContext;
import sailpoint.api.Workflower;
import sailpoint.object.Identity;
import sailpoint.object.Link;
import sailpoint.object.ProvisioningPlan;
import sailpoint.object.Workflow;
import sailpoint.object.WorkflowLaunch;
import sailpoint.tools.GeneralException;

public class CustomAPIService {

    private static final Logger log = LogManager.getLogger(CustomAPIService.class);

    public Map<String, Object> createAccount(SailPointContext context,
                                             String identityName,
                                             String applicationName) {

        Map<String, Object> response = new HashMap<>();

        try {

            log.info("===== Custom Account Creation API Started =====");

            /* ---------- VALIDATION ---------- */

            if(identityName == null || identityName.isEmpty()) {

                response.put("statusCode", 400);
                response.put("message", "Bad Request: identityName is required");
                return response;
            }

            if(applicationName == null || applicationName.isEmpty()) {

                response.put("statusCode", 400);
                response.put("message", "Bad Request: applicationName is required");
                return response;
            }

            log.info("Identity Name: " + identityName);
            log.info("Application Name: " + applicationName);

            /* ---------- CHECK IDENTITY ---------- */

            Identity identity = context.getObjectByName(Identity.class, identityName);

            if(identity == null) {

                log.error("Identity not found in SailPoint: " + identityName);

                response.put("statusCode", 404);
                response.put("message", "Identity '" + identityName + "' not found in SailPoint");

                return response;
            }

            log.info("Identity found: " + identityName);

            /* ---------- LOG EXISTING ACCOUNTS ---------- */

            if(identity.getLinks() != null && !identity.getLinks().isEmpty()) {

                for(Link link : identity.getLinks()) {

                    log.info("Existing Account -> App: "
                            + link.getApplicationName()
                            + " Native Identity: "
                            + link.getNativeIdentity());
                }

            } else {

                log.info("No existing accounts found for identity: " + identityName);
            }

            /* ---------- CREATE PROVISIONING PLAN ---------- */

            ProvisioningPlan plan = new ProvisioningPlan();
            plan.setIdentity(identity);

            ProvisioningPlan.AccountRequest accountRequest =
                    new ProvisioningPlan.AccountRequest();

            accountRequest.setApplication(applicationName);
            accountRequest.setOperation(ProvisioningPlan.AccountRequest.Operation.Create);

            plan.add(accountRequest);

            /* ---------- GET WORKFLOW ---------- */

            Workflow workflow = context.getObjectByName(Workflow.class, "LCM Provisioning");

            if(workflow == null) {

                log.error("LCM Provisioning workflow not found");

                response.put("statusCode", 500);
                response.put("message", "Internal Error: LCM Provisioning workflow not found");

                return response;
            }

            /* ---------- LAUNCH WORKFLOW ---------- */

            WorkflowLaunch wfLaunch = new WorkflowLaunch();

            wfLaunch.setWorkflowName(workflow.getName());
            wfLaunch.setCaseName("Custom API Provisioning - " + identityName);

            Map<String,Object> variables = new HashMap<>();

            variables.put("identityName", identityName);
            variables.put("plan", plan);

            wfLaunch.setVariables(variables);

            Workflower workflower = new Workflower(context);

            log.info("Launching workflow...");

            workflower.launch(wfLaunch);

            log.info("Workflow launched successfully");

            /* ---------- SUCCESS RESPONSE ---------- */

            response.put("statusCode", 200);
            response.put("message", "Account creation request submitted successfully");
            response.put("identity", identityName);
            response.put("application", applicationName);

            log.info("===== Custom Account Creation API Completed =====");

        }
        catch(SecurityException se) {

            log.error("Unauthorized access", se);

            response.put("statusCode", 401);
            response.put("message", "Unauthorized access");

        }
        catch(IllegalArgumentException iae) {

            log.error("Method not allowed", iae);

            response.put("statusCode", 405);
            response.put("message", "Method Not Allowed");

        }
        catch(Exception e) {

            log.error("Internal Server Error", e);

            response.put("statusCode", 500);
            response.put("message", "Internal Server Error: " + e.getMessage());
        }

        return response;
    }
}