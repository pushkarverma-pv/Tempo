<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Change password"/>
<%@ include file="_head.jspf" %>
<header class="topbar">
  <span class="logo">Tempo</span>
  <nav class="topbar-nav" aria-label="Password page navigation"><a href="${ctx}${dashboardPath}">Back to dashboard</a></nav>
</header>
<main class="auth-solo">
  <form method="post" action="${ctx}${passwordPath}" class="card narrow">
    <%@ include file="_csrf.jspf" %>
    <h2>Change password</h2>
    <%@ include file="_flash.jspf" %>
    <label>Current password<input type="password" name="currentPassword" autocomplete="current-password" required></label>
    <label>New password (min 6 characters)<input type="password" name="newPassword" minlength="6" autocomplete="new-password" required></label>
    <label>Confirm new password<input type="password" name="confirmPassword" minlength="6" autocomplete="new-password" required></label>
    <button class="btn" type="submit">Update password</button>
  </form>
</main>
</body></html>
