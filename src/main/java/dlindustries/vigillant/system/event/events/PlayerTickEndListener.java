package dlindustries.vigillant.system.event.events;

import dlindustries.vigillant.system.event.Event;
import dlindustries.vigillant.system.event.Listener;
import java.util.ArrayList;

public interface PlayerTickEndListener extends Listener {
   void onPlayerTickEnd();

   class PlayerTickEndEvent extends Event<PlayerTickEndListener> {
      @Override
      public void fire(ArrayList<PlayerTickEndListener> listeners) {
         listeners.forEach(PlayerTickEndListener::onPlayerTickEnd);
      }

      @Override
      public Class<PlayerTickEndListener> getListenerType() {
         return PlayerTickEndListener.class;
      }
   }
}
