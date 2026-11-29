/*
 * Copyright 2016 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.tightblog.bloggerui.controller;

import org.apache.commons.lang3.tuple.Pair;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.core.env.Environment;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.web.WebAttributes;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.util.StreamUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.tightblog.bloggerui.model.StartupConfiguration;
import org.tightblog.bloggerui.model.LookupValues;
import org.tightblog.config.DynamicProperties;
import org.tightblog.domain.GlobalRole;
import org.tightblog.domain.SharedTheme;
import org.tightblog.domain.User;
import org.tightblog.domain.UserStatus;
import org.tightblog.domain.UserWeblogRole;
import org.tightblog.domain.Weblog;
import org.tightblog.dao.UserDao;
import org.tightblog.dao.UserWeblogRoleDao;
import org.tightblog.dao.WebloggerPropertiesDao;
import org.tightblog.dto.WebloggerPropertiesDto;
import org.tightblog.security.MultiFactorAuthenticationProvider.InvalidVerificationCodeException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;
import org.tightblog.service.EmailService;
import org.tightblog.service.ThemeManager;
import org.tightblog.service.URLService;
import org.tightblog.service.WeblogEntryManager;
import org.tightblog.util.MapperUtils;
import org.tightblog.util.Utilities;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
public class UIController {

    private static final Logger LOG = LoggerFactory.getLogger(UIController.class);

    private final UserDao userDao;
    private final UserWeblogRoleDao userWeblogRoleDao;
    private final WebloggerPropertiesDao webloggerPropertiesDao;
    private final WeblogEntryManager weblogEntryManager;
    private final EmailService emailService;
    private final MessageSource messages;
    private final URLService urlService;
    private final LookupValues lookupValues;
    private final Environment environment;
    private final DynamicProperties dynamicProperties;
    private final ThemeManager themeManager;
    private volatile String bloggerUiIndexHtml;

    @Autowired
    public UIController(UserDao userDao,
                        WeblogEntryManager weblogEntryManager, UserWeblogRoleDao userWeblogRoleDao,
                        EmailService emailService, MessageSource messages,
                        WebloggerPropertiesDao webloggerPropertiesDao, URLService urlService,
                        Environment environment, ThemeManager themeManager, DynamicProperties dynamicProperties) {
        this.webloggerPropertiesDao = webloggerPropertiesDao;
        this.userDao = userDao;
        this.userWeblogRoleDao = userWeblogRoleDao;
        this.weblogEntryManager = weblogEntryManager;
        this.urlService = urlService;
        this.emailService = emailService;
        this.messages = messages;
        this.environment = environment;
        this.themeManager = themeManager;
        this.dynamicProperties = dynamicProperties;

        this.lookupValues = new LookupValues();
    }

    @Value("${mfa.enabled:true}")
    private boolean mfaEnabled;

    @RequestMapping(value = "/tb-ui/app/login")
    public ModelAndView login(@RequestParam(required = false) String activationCode,
                              @RequestParam(required = false) Boolean error,
                              HttpServletRequest request) {

        Map<String, Object> myMap = new HashMap<>();
        myMap.put("pageToUse", "login.jsp");
        myMap.put("pageTitleKey", "login.title");
        myMap.put("hasBanner", true);

        if (Boolean.TRUE.equals(error)) {
            Object maybeError = request.getSession().getAttribute(WebAttributes.AUTHENTICATION_EXCEPTION);
            String errorMessage;
            if (maybeError instanceof InvalidVerificationCodeException) {
                errorMessage = messages.getMessage("login.invalidAuthenticatorCode", null, request.getLocale());
            } else {
                errorMessage = messages.getMessage("error.password.mismatch", null, request.getLocale());
            }
            myMap.put("actionError", errorMessage);
        } else if (activationCode != null) {
            User user = userDao.findByRegistrationActivationCode(activationCode);

            if (user != null) {
                user.setRegistrationActivationCode(null);
                user.setStatus(UserStatus.EMAILVERIFIED);
                myMap.put("actionMessage", messages.getMessage("welcome.user.account.need.approval", null,
                        request.getLocale()));
                userDao.saveAndFlush(user);
                emailService.sendRegistrationApprovalRequest(user);
            } else {
                myMap.put("actionError", messages.getMessage("error.activate.user.invalidActivationCode", null,
                        request.getLocale()));
            }

        }
        return jspModelAndView("standard", myMap, null, null);
    }

    // return the CSRF token for inclusion in REST headers
    // used by Vue app
    @GetMapping("/tb-ui/app/csrf")
    @ResponseBody
    public Map<String, String> csrfToken(HttpServletRequest request) {
        CsrfToken token = (CsrfToken) request.getAttribute("_csrf");
        Map<String, String> tokenMap = new HashMap<>();
        tokenMap.put("token", token.getToken());
        tokenMap.put("headerName", token.getHeaderName());
        tokenMap.put("parameterName", token.getParameterName());
        return tokenMap;
    }

    @RequestMapping(value = "/tb-ui/app/logout")
    public void logout(HttpServletRequest request, HttpServletResponse response) throws IOException {
        request.getSession().invalidate();
        response.sendRedirect(request.getContextPath() + "/?nocache=" + new Date());
    }

    @RequestMapping(value = "/tb-ui/app/relogin")
    public void logoutAndLogin(HttpServletRequest request, HttpServletResponse response) throws IOException {
        request.getSession().invalidate();
        response.sendRedirect(request.getContextPath() + "/tb-ui/app/login-redirect");
    }

    @RequestMapping(value = "/tb-ui/app/login-redirect")
    public void loginRedirect(Principal principal, HttpServletRequest request, HttpServletResponse response) throws IOException {

        if (principal == null) {
            // trigger call to login page
            response.sendRedirect(request.getContextPath() + "/tb-ui/index.html#/app/myBlogs");
        } else {
            User user = userDao.findEnabledByUserName(principal.getName());

            if (mfaEnabled && ((UsernamePasswordAuthenticationToken) principal).getAuthorities().stream().anyMatch(
                            role -> GlobalRole.MISSING_MFA_SECRET.name().equals(role.getAuthority()))) {
                response.sendRedirect(request.getContextPath() + "/tb-ui/app/scanCode");
            } else if (!GlobalRole.ADMIN.equals(user.getGlobalRole())) {
                response.sendRedirect(request.getContextPath() + "/tb-ui/index.html#/app/myBlogs");
            } else {
                List<UserWeblogRole> roles = userWeblogRoleDao.findByUser(user);

                if (!roles.isEmpty()) {
                    response.sendRedirect(request.getContextPath() + "/tb-ui/index.html#/app/myBlogs");
                } else {
                    // admin has no blog yet, possibly initial setup.
                    response.sendRedirect(request.getContextPath() + "/tb-ui/admin/globalConfig");
                }
            }
        }
    }

    @RequestMapping(value = "/tb-ui/app/register")
    public String redirect() {
        // Using HTML 5 history mode, so forward: with no Vue fragments
        LOG.info("Forwarding to Vue app for user registration");
        return "forward:/tb-ui/index.html";
    }

    @GetMapping(value = "/tb-ui/index.html", produces = "text/html;charset=UTF-8")
    @ResponseBody
    public String bloggerUiIndex(HttpServletRequest request) throws IOException {
        // The base must be in the original HTML so the browser's preload scanner uses
        // the right asset paths before parsing the rest of the document.
        String html = bloggerUiIndexHtml;
        if (html == null) {
            synchronized (this) {
                html = bloggerUiIndexHtml;
                if (html == null) {
                    try (var input = new ClassPathResource("static/tb-ui/index.html").getInputStream()) {
                        html = StreamUtils.copyToString(input, StandardCharsets.UTF_8)
                                .replace("__TB_UI_BASE__", request.getContextPath() + "/tb-ui/");
                        bloggerUiIndexHtml = html;
                    }
                }
            }
        }
        return html;
    }

    @RequestMapping(value = "/tb-ui/app/get-default-blog")
    public void getDefaultBlog(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Weblog defaultBlog = webloggerPropertiesDao.findOrNull().getMainBlog();
        String path;

        if (defaultBlog != null) {
            path = '/' + defaultBlog.getHandle();
        } else {
            // new install?  Redirect to register or login page based on whether a user has already been created.
            long userCount = userDao.count();
            if (userCount == 0) {
                path = "/tb-ui/app/register";
            } else {
                path = "/tb-ui/app/login-redirect";
            }
        }

        String redirect = request.getContextPath() + path;
        response.sendRedirect(redirect);
    }

    @GetMapping(value = "/tb-ui/app/any/sessioninfo")
    @ResponseBody
    public Map<String, Object> getSessionInfo(Principal principal) {
        if (principal != null) {
            User user = userDao.findEnabledByUserName(principal.getName());
            return getSessionInfo(user, null);
        } else {
            return getSessionInfo(null, null);
        }
    }

    @GetMapping(value = "/tb-ui/app/any/webloggerproperties")
    @ResponseBody
    public WebloggerPropertiesDto getWebloggerProperties() {
        return MapperUtils.toDto(webloggerPropertiesDao.findOrNull());
    }

    private Map<String, Object> getSessionInfo(User user, Weblog weblog) {
        Map<String, Object> map = new HashMap<>();
        map.put("authenticatedUser", user);
        map.put("actionWeblog", weblog);
        if (weblog != null) {
            map.put("actionWeblogURL", urlService.getWeblogURL(weblog));
        }
        map.put("absoluteUrl", dynamicProperties.getAbsoluteUrl());
        map.put("userIsAdmin", user != null && GlobalRole.ADMIN.equals(user.getGlobalRole()));
        map.put("userCanCreateBlogs", user != null && user.hasEffectiveGlobalRole(GlobalRole.BLOGCREATOR));
        map.put("userNeedsMFARegistration", user != null && GlobalRole.MISSING_MFA_SECRET.equals(user.getGlobalRole()));

        // TODO: remove below (in favor of /startupconfig) once Vue conversion complete
        map.put("mfaEnabled", mfaEnabled);
        map.put("tightblogVersion", environment.getRequiredProperty("weblogger.version"));
        map.put("tightblogRevision", environment.getRequiredProperty("weblogger.revision"));
        map.put("registrationPolicy", webloggerPropertiesDao.findOrNull().getRegistrationPolicy());
        return map;
    }

    @GetMapping(value = "/tb-ui/app/authoring/lookupvalues")
    @ResponseBody
    public LookupValues getLookupValues() {
        if (lookupValues.getSharedThemeMap().isEmpty()) {
            lookupValues.getSharedThemeMap().putAll(themeManager.getEnabledSharedThemesList().stream()
                    .collect(Utilities.toLinkedHashMap(SharedTheme::getId, st -> st)));
        }

        return lookupValues;
    }

    @GetMapping(value = "/tb-ui/app/authoring/startupconfig")
    @ResponseBody
    public StartupConfiguration getStartupConfig() {
        StartupConfiguration gcm = new StartupConfiguration();
        gcm.setShowMediaFileTab(environment.getProperty("media.file.showTab", Boolean.class, true));
        gcm.setMfaEnabled(environment.getProperty("mfa.enabled", Boolean.class, false));
        gcm.setTightblogVersion(environment.getRequiredProperty("weblogger.version"));
        gcm.setTightblogRevision(environment.getRequiredProperty("weblogger.revision"));
        gcm.setSearchEnabled(environment.getProperty("search.enabled", Boolean.class, false));
        gcm.setAbsoluteSiteURL(dynamicProperties.getAbsoluteUrl());
        return gcm;
    }

    private ModelAndView jspModelAndView(String actionName, Map<String, Object> map, User user, Weblog weblog) {
        if (map == null) {
            map = new HashMap<>();
        }
        map.putAll(getSessionInfo(user, weblog));
        return new ModelAndView(actionName, map);
    }

    @RequestMapping(value = "/tb-ui/app/unsubscribeNotifications")
    public ModelAndView unsubscribe(@RequestParam String commentId) {
        Pair<String, Boolean> results = weblogEntryManager.stopNotificationsForCommenter(commentId);
        // populate the rendering model
        Map<String, Object> initData = new HashMap<>();
        initData.put("pageToUse", "UnsubscribeNotifications");
        initData.put("pageTitleKey", "unsubscribed.header.title");
        initData.put("tightblogVersion", environment.getRequiredProperty("weblogger.version"));
        initData.put("found", results.getRight());
        initData.put("weblogEntryTitle", results.getLeft());
        initData.put("messages", messages);
        return new ModelAndView("NoNavPage", initData);
    }

    // catch-all endpoints to route to Vue API
    // for URLs entered directly in the browser
    // https://stackoverflow.com/a/59290035/1207540
    @RequestMapping(value = "/tb-ui/admin/**")
    public String redirectAdmin() {
        // Forward to home page so that route in browser URL is preserved.
        // Vue will handle the route.
        return "forward:/tb-ui/index.html";
    }

    @RequestMapping(value = "/tb-ui/app/**")
    public String redirectApp() {
        return "forward:/tb-ui/index.html";
    }

}
