<%--
  Licensed to the Apache Software Foundation (ASF) under one or more
  contributor license agreements.  The ASF licenses this file to You
  under the Apache License, Version 2.0 (the "License"); you may not
  use this file except in compliance with the License.
  You may obtain a copy of the License at

      http://www.apache.org/licenses/LICENSE-2.0

  Unless required by applicable law or agreed to in writing, software
  distributed under the License is distributed on an "AS IS" BASIS,
  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
  See the License for the specific language governing permissions and
  limitations under the License.  For additional information regarding
  copyright in this work, please see the NOTICE file in the top level
  directory of this distribution.

  Source file modified from the original ASF source; all changes made
  are also under Apache License.
--%>
<%@ include file="/WEB-INF/jsps/tightblog-taglibs.jsp" %>
<%@ taglib uri="http://www.springframework.org/security/tags" prefix="sec" %>

<h1><fmt:message key="${pageTitleKey}"/></h1>

<%-- Success Message --%>
<c:if test='${actionMessage != null && !"".equals(actionMessage)}'>
    <div class="alert alert-success">
        <c:out value="${actionMessage}"/>
    </div>
</c:if>

<%-- Error Message --%>
<c:if test='${actionError != null && !"".equals(actionError)}'>
    <div class="alert alert-danger">
        <c:out value="${actionError}"/>
    </div>
</c:if>

<c:choose>
    <c:when test='${mfaEnabled}'>
        <p><fmt:message key="login.prompt.totp" /></p>
    </c:when>
    <c:otherwise>
        <p><fmt:message key="login.prompt" /></p>
    </c:otherwise>
</c:choose>

<form method="post" id="loginForm"
      action="<c:url value='/tb_j_security_check'/>">

    <sec:csrfInput/>

    <table width="80%">

        <tr>
            <td width="20%" align="right"><fmt:message key="login.userName" /></td>
            <td width="80%">
                <input type="text" name="username" autocomplete="username" id="j_username" size="25" onBlur="this.value=this.value.trim()"/>
            </td>
        </tr>

        <tr>
            <td width="20%" align="right"><fmt:message key="login.password" /></td>
            <td width="80%">
                <!-- my password for local development -->
                <div class="login-password-wrapper">
                    <input type="password" name="password" autocomplete="current-password" id="j_password" size="20" onBlur="this.value=this.value.trim()"/>
                    <button type="button" class="password-visibility-toggle" id="togglePasswordVisibility"
                            aria-label="Toggle password visibility" aria-controls="j_password" aria-pressed="false"
                            title="Toggle password visibility">
                        <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor"
                             stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                            <path d="M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7S2 12 2 12z"/>
                            <circle cx="12" cy="12" r="3"/>
                            <path id="passwordVisibilitySlash" d="M3 3l18 18" style="display: none"/>
                        </svg>
                    </button>
                </div>
            </td>
        </tr>

        <c:if test='${mfaEnabled}'>
            <tr>
                <td width="20%" align="right"><fmt:message key="login.totpCode" /></td>
                <td width="80%">
                    <input type="text" name="totpCode" size="20" onBlur="this.value=this.value.trim()" autocomplete="off"/>
                </td>
            </tr>
        </c:if>

        <tr>
            <td width="20%"></td>
            <td width="80%">
                <input type="submit" name="login" id="login" value="<fmt:message key='login.login' />" />
                <input type="reset" name="reset" id="reset" value="<fmt:message key='login.reset' />"
                    onclick="document.getElementById('j_username').focus()" />
            </td>
        </tr>

    </table>
</form>

<script>
    (function () {
        const passwordInput = document.getElementById('j_password');
        const toggleButton = document.getElementById('togglePasswordVisibility');
        const slash = document.getElementById('passwordVisibilitySlash');

        toggleButton.addEventListener('click', function () {
            const showPassword = passwordInput.type === 'password';
            passwordInput.type = showPassword ? 'text' : 'password';
            toggleButton.setAttribute('aria-pressed', String(showPassword));
            slash.style.display = showPassword ? 'inline' : 'none';
        });
    })();
</script>
