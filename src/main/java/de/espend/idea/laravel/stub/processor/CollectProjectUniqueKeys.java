package de.espend.idea.laravel.stub.processor;

import consulo.project.Project;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.application.util.function.Processor;
import consulo.language.psi.stub.FileBasedIndex;
import consulo.index.io.ID;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

/**
 * @author Daniel Espendiller <daniel@espendiller.net>
 */
public class CollectProjectUniqueKeys implements Processor<String> {

    private final Project project;

    private final ID id;

    private final Set<String> stringSet;

    public CollectProjectUniqueKeys(Project project, ID id) {
        this.project = project;
        this.id = id;
        this.stringSet = new HashSet<>();
    }

    @Override
    public boolean process(String s) {
        this.stringSet.add(s);
        return true;
    }

    public Set<String> getResult() {
        Set<String> set = new HashSet<>();

        for (String key : stringSet) {
            Collection fileCollection = FileBasedIndex.getInstance().getContainingFiles(id, key, GlobalSearchScope.allScope(project));
            if (fileCollection.size() > 0) {
                set.add(key);
            }
        }

        return set;
    }

    public static Set<String> collect(Project project, ID<String, ?> id) {
        CollectProjectUniqueKeys collector = new CollectProjectUniqueKeys(project, id);
        FileBasedIndex.getInstance().processAllKeys(id, collector, project);
        return collector.getResult();
    }
}