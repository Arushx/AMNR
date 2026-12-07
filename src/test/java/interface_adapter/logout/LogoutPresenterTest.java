package interface_adapter.logout;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import interface_adapter.ViewManagerModel;
import interface_adapter.logged_in.LoggedInViewModel;
import interface_adapter.login.LoginViewModel;
import interface_adapter.watchlist.WatchlistViewModel;
import java.beans.PropertyChangeEvent;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.logout.LogoutOutputData;

class LogoutPresenterTest {

  private ViewManagerModel viewManagerModel;
  private LoggedInViewModel loggedInViewModel;
  private LoginViewModel loginViewModel;
  private WatchlistViewModel watchlistViewModel;
  private LogoutPresenter presenter;
  private List<PropertyChangeEvent> viewManagerEvents;
  private List<PropertyChangeEvent> loggedInEvents;
  private List<PropertyChangeEvent> loginEvents;
  private List<PropertyChangeEvent> watchlistEvents;

  @BeforeEach
  void setUp() {
    viewManagerModel = new ViewManagerModel();
    loggedInViewModel = new LoggedInViewModel();
    loginViewModel = new LoginViewModel();
    watchlistViewModel = new WatchlistViewModel();
    presenter =
        new LogoutPresenter(
            viewManagerModel, loggedInViewModel, loginViewModel, watchlistViewModel);
    viewManagerEvents = new ArrayList<>();
    loggedInEvents = new ArrayList<>();
    loginEvents = new ArrayList<>();
    watchlistEvents = new ArrayList<>();
    viewManagerModel.addPropertyChangeListener(viewManagerEvents::add);
    loggedInViewModel.addPropertyChangeListener(loggedInEvents::add);
    loginViewModel.addPropertyChangeListener(loginEvents::add);
    watchlistViewModel.addPropertyChangeListener(watchlistEvents::add);

    loggedInViewModel.setUsername("Andrew");
    watchlistViewModel.setUsername("Andrew");
    watchlistViewModel.setSymbols(List.of("AAPL", "MSFT"));
    watchlistViewModel.setMessage("Added MSFT");
    loginViewModel.setPassword("pw");
    loginViewModel.setError("Incorrect password");
  }

  @Test
  void successSwitchesToLogin() {
    presenter.prepareSuccessView(new LogoutOutputData("Andrew"));

    assertEquals(LoginViewModel.VIEW_NAME, viewManagerModel.getActiveView());
    assertEquals(1, viewManagerEvents.size());
  }

  @Test
  void successForgetsWhoIsLoggedIn() {
    presenter.prepareSuccessView(new LogoutOutputData("Andrew"));

    assertEquals("", loggedInViewModel.getUsername());
    assertEquals(1, loggedInEvents.size());
  }

  @Test
  void successClearsTheWatchlist() {
    presenter.prepareSuccessView(new LogoutOutputData("Andrew"));

    assertEquals("", watchlistViewModel.getUsername());
    assertEquals(List.of(), watchlistViewModel.getSymbols());
    assertNull(watchlistViewModel.getMessage());
    assertNull(watchlistViewModel.getError());
    assertEquals(1, watchlistEvents.size());
  }

  @Test
  void successFillsUsernameIntoLoginForm() {
    presenter.prepareSuccessView(new LogoutOutputData("Andrew"));

    assertEquals("Andrew", loginViewModel.getUsername());
    assertEquals("", loginViewModel.getPassword());
    assertNull(loginViewModel.getError());
    assertEquals(1, loginEvents.size());
  }
}
