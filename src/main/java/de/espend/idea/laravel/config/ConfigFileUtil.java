package de.espend.idea.laravel.config;

import consulo.project.Project;
import consulo.util.lang.StringUtil;
import consulo.virtualFileSystem.VirtualFile;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ConfigFileUtil
{
    private static final Pattern configFilePattern = Pattern.compile(".*/config/([\\w-/]+).php$");

    public static ConfigFileMatchResult matchConfigFile(Project project, VirtualFile virtualFile) {
        String projectPath = project.getBaseDir().getPath();
        String path = StringUtil.trimStart(virtualFile.getPath(), projectPath);

        Matcher m = configFilePattern.matcher(path);

        // config/app.php
        // config/testing/app.php
        if(m.matches()) {
            return new ConfigFileMatchResult(true, m.group(1).replace('/', '.'));
        } else {
            return ConfigFileMatchResult.NO_MATCH;
        }
    }

    public static class ConfigFileMatchResult
    {
        static final ConfigFileMatchResult NO_MATCH = new ConfigFileMatchResult(false, "");

        private boolean matches;

        private String keyPrefix;

        ConfigFileMatchResult(boolean matches, String keyPrefix) {
            this.matches = matches;
            this.keyPrefix = keyPrefix;
        }

        public boolean matches() {
            return matches;
        }

        public String getKeyPrefix() {
            return keyPrefix;
        }
    }
}
