package edu.towson.cosc442.halls7800.quest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.engine.GameSession;
import edu.towson.cosc442.halls7800.entity.Npc;
import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import edu.towson.cosc442.halls7800.item.Inventory;
import edu.towson.cosc442.halls7800.item.QuestItem;
import edu.towson.cosc442.halls7800.world.Position;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.IntRange;
import org.junit.jupiter.api.Test;

class QuestLogTest {

    @Property
    void countQuestItemsUsesStackQuantity(@ForAll @IntRange(min = 1, max = 10) int quantity) {
        Inventory inventory = new Inventory();
        QuestItem pages = new QuestItem(QuestItem.Kind.REQUIREMENTS_PAGE, quantity);
        assertTrue(inventory.add(pages));

        assertEquals(quantity, QuestLog.countQuestItems(inventory, QuestItem.Kind.REQUIREMENTS_PAGE));
    }

    @Test
    void countQuestItemsIgnoresOtherQuestItemKinds() {
        Inventory inventory = new Inventory();
        assertTrue(inventory.add(new QuestItem(QuestItem.Kind.DIPLOMA, 1)));

        assertEquals(0, QuestLog.countQuestItems(inventory, QuestItem.Kind.REQUIREMENTS_PAGE));
    }

    @Test
    void requirementsPagesInOneStackReadyAndCompleteQuest() {
        GameSession session = new GameSession(1L,
                new FixedFloorSource().add("Hub", "#####", "#@..#", "#####"), "Tester");
        Npc archivist = new Npc(Npc.Role.ARCHIVIST, new Position(1, 1));
        Quest pages = session.quests().get(Quest.Id.LOST_REQUIREMENTS);
        Conversations.talk(session, archivist);
        QuestItem stackedPages = new QuestItem(QuestItem.Kind.REQUIREMENTS_PAGE, 3);
        assertTrue(session.player().inventory().add(stackedPages));

        session.quests().update(session);

        assertEquals(3, pages.progress());
        assertEquals(Quest.State.READY, pages.state());
        String response = Conversations.talk(session, archivist);

        assertTrue(response.contains("All three pages!"));
        assertEquals(Quest.State.COMPLETED, pages.state());
        assertFalse(session.player().inventory().items().contains(stackedPages));
        assertEquals(Conversations.REQUIREMENTS_GOLD, session.player().gold());
    }
}
