package interface_adapter.logout;

import interface_adapter.ViewManagerModel;
import interface_adapter.logged_in.LoggedInViewModel;
import interface_adapter.login.LoginViewModel;
import interface_adapter.watchlist.WatchlistViewModel;
import java.util.List;
import use_case.logout.LogoutOutputBoundary;
import use_case.logout.LogoutOutputData;

/**
 * Updates the view models after a logout: forgets who is logged in, clears their watchlist from
 * the screen, puts their username back in the login form and switches to the login view.
 */
public class LogoutPresenter implements LogoutOutputBoundary {

  private final ViewManagerModel viewManagerModel;
  private final LoggedInViewModel loggedInViewModel;
  private final LoginViewModel loginViewModel;
  private final WatchlistViewModel watchlistViewModel;

  /**
   * Creates the presenter.
   *
   * @param viewManagerModel switches the active view
   * @param loggedInViewModel who is logged in
   * @param loginViewModel what the login view shows
   * @param watchlistViewModel the logged-in user's saved stocks
   */
  public LogoutPresenter(
      ViewManagerModel viewManagerModel,
      LoggedInViewModel loggedInViewModel,
      LoginViewModel loginViewModel,
      WatchlistViewModel watchlistViewModel) {
    this.viewManagerModel = viewManagerModel;
    this.loggedInViewModel = loggedInViewModel;
    this.loginViewModel = loginViewModel;
    this.watchlistViewModel = watchlistViewModel;
  }

  @Override
  public void prepareSuccessView(LogoutOutputData outputData) {
    loggedInViewModel.setUsername("");
    loggedInViewModel.firePropertyChange();

    watchlistViewModel.setUsername("");
    watchlistViewModel.setSymbols(List.of());
    watchlistViewModel.setMessage(null);
    watchlistViewModel.setError(null);
    watchlistViewModel.firePropertyChange();

    loginViewModel.setUsername(outputData.getUsername());
    loginViewModel.setPassword("");
    loginViewModel.setError(null);
    loginViewModel.firePropertyChange();

    viewManagerModel.setActiveView(loginViewModel.getViewName());
    viewManagerModel.firePropertyChange();
  }
}
