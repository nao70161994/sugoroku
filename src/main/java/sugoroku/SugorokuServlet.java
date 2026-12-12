package sugoroku;

import java.io.IOException;
import java.io.Serializable;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntSupplier;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet("/SugorokuServlet")
public class SugorokuServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private static final int GOAL = 20;
    private static final String GAME_ATTRIBUTE = SugorokuServlet.class.getName() + ".game";

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        int position = game(request.getSession()).position();
        request.setAttribute("foo", "ロ".repeat(position) + "①");
        request.setAttribute("atGoal", position == GOAL);
        request.getRequestDispatcher("/WEB-INF/Sugorku.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        String action = request.getParameter("action");
        if ("roll".equals(action)) {
            game(request.getSession()).roll(this::rollDie);
        } else if ("restart".equals(action)) {
            game(request.getSession()).restart();
        } else {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        // Redirect to a read-only GET so refreshing never resubmits a roll.
        String location = response.encodeRedirectURL(request.getContextPath() + request.getServletPath());
        response.setStatus(HttpServletResponse.SC_SEE_OTHER);
        response.setHeader("Location", location);
    }

    int rollDie() {
        return ThreadLocalRandom.current().nextInt(1, 7);
    }

    // One servlet handles this mapping. Lock only lookup and initialization here;
    // reads and writes thereafter use the separate state lock for each session.
    private synchronized Game game(HttpSession session) {
        Game game = (Game) session.getAttribute(GAME_ATTRIBUTE);
        if (game == null) {
            game = new Game();
            session.setAttribute(GAME_ATTRIBUTE, game);
        }
        return game;
    }

    private static final class Game implements Serializable {
        private static final long serialVersionUID = 1L;
        private int position;

        synchronized int position() {
            return position;
        }

        synchronized void roll(IntSupplier die) {
            if (position < GOAL) {
                position = Math.min(GOAL, position + die.getAsInt());
            }
        }

        synchronized void restart() {
            position = 0;
        }
    }
}
