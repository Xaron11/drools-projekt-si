package pl.put.si.wine.engine;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;

import org.kie.api.KieBase;
import org.kie.api.KieServices;
import org.kie.api.definition.type.FactType;
import org.kie.api.event.rule.DefaultRuleRuntimeEventListener;
import org.kie.api.event.rule.ObjectDeletedEvent;
import org.kie.api.event.rule.ObjectInsertedEvent;
import org.kie.api.runtime.KieContainer;
import org.kie.api.runtime.KieSession;
import org.kie.api.runtime.rule.FactHandle;

public class ExpertSystem {

    private static final String RULES_PACKAGE = "pl.put.si.wine.rules";

    private final KieContainer container;
    private final FactType questionType;
    private final FactType numericQuestionType;
    private final FactType answerType;
    private final FactType numericAnswerType;
    private final FactType recommendationType;
    private final FactType quantityType;

    private KieSession session;
    // Questions currently in working memory, in insertion order
    private final List<Object> questions = new ArrayList<>();
    private final List<Object> recommendations = new ArrayList<>();
    private final List<Object> quantities = new ArrayList<>();
    // Answers given so far
    private final Deque<FactHandle> answers = new ArrayDeque<>();
    private Object reopened;

    public ExpertSystem() {
        container = KieServices.Factory.get().getKieClasspathContainer();
        KieBase kieBase = container.getKieBase("wine");
        questionType = kieBase.getFactType(RULES_PACKAGE, "Question");
        numericQuestionType = kieBase.getFactType(RULES_PACKAGE, "NumericQuestion");
        answerType = kieBase.getFactType(RULES_PACKAGE, "Answer");
        numericAnswerType = kieBase.getFactType(RULES_PACKAGE, "NumericAnswer");
        recommendationType = kieBase.getFactType(RULES_PACKAGE, "Recommendation");
        quantityType = kieBase.getFactType(RULES_PACKAGE, "Quantity");
        restart();
    }

    public void restart() {
        if (session != null) {
            session.dispose();
        }
        questions.clear();
        recommendations.clear();
        quantities.clear();
        answers.clear();
        reopened = null;
        session = container.newKieSession("wine-session");
        session.addEventListener(new DefaultRuleRuntimeEventListener() {
            @Override
            public void objectInserted(ObjectInsertedEvent event) {
                track(event.getObject()).ifPresent(list -> list.add(event.getObject()));
            }

            @Override
            public void objectDeleted(ObjectDeletedEvent event) {
                track(event.getOldObject()).ifPresent(list -> list.remove(event.getOldObject()));
            }
        });
        session.fireAllRules();
    }

    private Optional<List<Object>> track(Object fact) {
        if (questionType.getFactClass().isInstance(fact)) {
            return Optional.of(questions);
        }
        if (recommendationType.getFactClass().isInstance(fact)) {
            return Optional.of(recommendations);
        }
        if (quantityType.getFactClass().isInstance(fact)) {
            return Optional.of(quantities);
        }
        return Optional.empty();
    }

    public Optional<Object> currentQuestion() {
        return questions.stream().filter(question -> questionId(question).equals(reopened)).findFirst()
                .or(() -> questions.stream().findFirst());
    }

    public List<Object> recommendations() {
        return List.copyOf(recommendations);
    }

    public Optional<Integer> bottles() {
        return quantities.stream().findFirst().map(quantity -> (Integer) quantityType.get(quantity, "bottles"));
    }

    public boolean canGoBack() {
        return !answers.isEmpty();
    }

    public void answer(Object question, List<?> selected) {
        Object answer = newInstance(answerType);
        answerType.set(answer, "question", questionId(question));
        answerType.set(answer, "selected", List.copyOf(selected));
        insert(answer);
    }

    public void answer(Object question, int value) {
        Object answer = newInstance(numericAnswerType);
        numericAnswerType.set(answer, "question", questionId(question));
        numericAnswerType.set(answer, "selected", List.of());
        numericAnswerType.set(answer, "value", value);
        insert(answer);
    }

    private void insert(Object answer) {
        reopened = null;
        answers.push(session.insert(answer));
        session.fireAllRules();
    }

    public void back() {
        FactHandle last = answers.pop();
        reopened = answeredQuestion(session.getObject(last));
        session.delete(last);
        session.fireAllRules();
    }

    public List<Object> answerHistory() {
        List<Object> history = new ArrayList<>();
        answers.descendingIterator().forEachRemaining(handle -> history.add(session.getObject(handle)));
        return history;
    }

    public Object questionId(Object question) {
        return questionType.get(question, "id");
    }

    public Object selectionKind(Object question) {
        return questionType.get(question, "kind");
    }

    public boolean isMultipleChoice(Object question) {
        return ((Enum<?>) selectionKind(question)).name().equals("MULTIPLE");
    }

    public boolean isNumeric(Object question) {
        return numericQuestionType.getFactClass().isInstance(question);
    }

    public int numberSetting(Object question, String setting) {
        return (Integer) numericQuestionType.get(question, setting);
    }

    public List<?> options(Object question) {
        return (List<?>) questionType.get(question, "options");
    }

    public Object answeredQuestion(Object answer) {
        return answerType.get(answer, "question");
    }

    public List<?> selected(Object answer) {
        return (List<?>) answerType.get(answer, "selected");
    }

    public Optional<Integer> numericValue(Object answer) {
        return numericAnswerType.getFactClass().isInstance(answer)
                ? Optional.of((Integer) numericAnswerType.get(answer, "value"))
                : Optional.empty();
    }

    public Object wine(Object recommendation) {
        return recommendationType.get(recommendation, "wine");
    }

    public String reason(Object recommendation) {
        return (String) recommendationType.get(recommendation, "reason");
    }

    private static Object newInstance(FactType type) {
        try {
            return type.newInstance();
        } catch (InstantiationException | IllegalAccessException e) {
            throw new IllegalStateException("Cannot create " + type.getName(), e);
        }
    }
}
