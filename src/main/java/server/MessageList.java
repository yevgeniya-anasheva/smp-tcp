package server;

import protocol.Message;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Thread-safe messages implementation
 * Messages are kept in a synchronized ArrayList, keyed by sender username.
 */
public class MessageList {

    /* synchronized list is used to make sure only 1 thread can access the list at a time, making it thread-safe
    *  synchronized (messages) lines ensure that the list is blocked from modification, so other threads
    *  can't modify it while it's being read
    */
    private final List<Message> messages = Collections.synchronizedList(new ArrayList<>());

    public void addMessage(String sender, String content) {
        messages.add(new Message(sender, content));
    }

    public List<Message> getAllMessages() {
        synchronized (messages) {
            return new ArrayList<>(messages);
        }
    }

    public List<Message> getMessagesBySender(String sender) {
        synchronized (messages) {
            List<Message> result = new ArrayList<>();
            for (Message m : messages) {
                if (m.getSender().equalsIgnoreCase(sender)) {
                    result.add(m);
                }
            }
            return result;
        }
    }
}
