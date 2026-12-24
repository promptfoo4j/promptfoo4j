package io.github.promptfoo4j.junit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.promptfoo4j.core.ConfigException;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class RecordBinderTest {

    record Ticket(String customer, String problem) {}

    record Numbers(int count, long total, double rate, Integer boxed, BigDecimal exact, boolean urgent) {}

    record Order(Ticket ticket, List<Item> items, Map<String, Integer> stock, Object anything) {}

    record Item(String name, Optional<Integer> quantity) {}

    record Tree(String name, List<Tree> children) {}

    record Validated(String name) {
        Validated {
            if (name.isEmpty()) {
                throw new IllegalArgumentException("empty name");
            }
        }
    }

    record WithDate(java.time.LocalDate date) {}

    record WithNestedDate(List<WithDate> dates) {}

    record WithIntegerKeys(Map<Integer, String> names) {}

    record Generic<T>(T value) {}

    @Test
    void fillsTheComponentsWithTheVariablesOfTheSameName() {
        assertThat(bind(Ticket.class, Map.of("customer", "Ana", "problem", "late", "other", 1)))
                .isEqualTo(new Ticket("Ana", "late"));
    }

    @Test
    void acceptsNumbersThatFitTheType() {
        assertThat(bind(
                        Numbers.class,
                        Map.of("count", 1, "total", 2, "rate", 3, "boxed", 4, "exact", 0.5, "urgent", true)))
                .isEqualTo(new Numbers(1, 2, 3, 4, new BigDecimal("0.5"), true));
    }

    @Test
    void fillsNestedValues() {
        assertThat(bind(
                        Order.class,
                        Map.of(
                                "ticket", Map.of("customer", "Ana", "problem", "late"),
                                "items", List.of(Map.of("name", "lamp", "quantity", 2), Map.of("name", "cup")),
                                "stock", Map.of("lamp", 3),
                                "anything", List.of(1, "a"))))
                .isEqualTo(new Order(
                        new Ticket("Ana", "late"),
                        List.of(new Item("lamp", Optional.of(2)), new Item("cup", Optional.empty())),
                        Map.of("lamp", 3),
                        List.of(1, "a")));
    }

    @Test
    void acceptsRecordsThatContainThemselves() {
        assertThat(bind(Tree.class, Map.of("name", "a", "children", List.of(Map.of("name", "b", "children", List.of())))))
                .isEqualTo(new Tree("a", List.of(new Tree("b", List.of()))));
    }

    @Test
    void aNullVariableIsNotSet() {
        Map<String, Object> vars = new HashMap<>();
        vars.put("name", "cup");
        vars.put("quantity", null);
        assertThat(bind(Item.class, vars)).isEqualTo(new Item("cup", Optional.empty()));

        vars.put("name", null);
        assertThatThrownBy(() -> bind(Item.class, vars))
                .hasMessage("Item.name: the variable \"name\" is not set");
    }

    @Test
    void reportsTheVariableThatDoesNotMatch() {
        assertThatThrownBy(() -> bind(Ticket.class, Map.of("customer", "Ana")))
                .hasMessage("Ticket.problem: the variable \"problem\" is not set");
        assertThatThrownBy(() -> bind(Ticket.class, Map.of("customer", 1, "problem", "x")))
                .hasMessage("Ticket.customer: the variable \"customer\" must be a string, but it is a number");
        assertThatThrownBy(() -> bind(Item.class, Map.of("name", "cup", "quantity", "2")))
                .hasMessage("Item.quantity: the variable \"quantity\" must be an integer, but it is a string");
        assertThatThrownBy(() -> bind(Item.class, Map.of("name", "cup", "quantity", 1.5)))
                .hasMessage("Item.quantity: the variable \"quantity\" must be an integer, but it is a number");
        assertThatThrownBy(() -> bind(Order.class, Map.of(
                        "ticket", Map.of("customer", "Ana", "problem", "late"),
                        "items", Arrays.asList(Map.of("name", "lamp"), Map.of()))))
                .hasMessage("Order.items: the variable \"items[1].name\" is not set");
        assertThatThrownBy(() -> bind(Order.class, Map.of("ticket", "Ana")))
                .hasMessage("Order.ticket: the variable \"ticket\" must be an object, but it is a string");
    }

    @Test
    void keepsTheExceptionOfTheConstructor() {
        assertThatThrownBy(() -> bind(Validated.class, Map.of("name", "")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("empty name");
    }

    @Test
    void rejectsTypesThatCannotBeFilled() {
        assertThatCode(() -> RecordBinder.check(Tree.class)).doesNotThrowAnyException();
        assertThatThrownBy(() -> RecordBinder.check(WithNestedDate.class))
                .isInstanceOf(ConfigException.class)
                .hasMessageContaining("WithDate.date")
                .hasMessageContaining("java.time.LocalDate");
        assertThatThrownBy(() -> RecordBinder.check(WithIntegerKeys.class)).hasMessageContaining("WithIntegerKeys.names");
        assertThatThrownBy(() -> RecordBinder.check(Generic.class)).hasMessageContaining("Generic.value");
    }

    private static Object bind(Class<?> type, Map<String, Object> vars) {
        RecordBinder.check(type);
        return RecordBinder.bind(type, vars);
    }
}
