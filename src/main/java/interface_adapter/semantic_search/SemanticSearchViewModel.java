package interface_adapter.semantic_search;

import interface_adapter.ViewModel;

/**
 * Holds the semantic search view's current state and tells listening views when it changes
 * (Observer).
 */
public class SemanticSearchViewModel extends ViewModel {

  public static final String VIEW_NAME = "semantic search";

  private SemanticSearchState state = new SemanticSearchState();

  /** Creates the view model with an empty state. */
  public SemanticSearchViewModel() {
    super(VIEW_NAME);
  }

  public SemanticSearchState getState() {
    return state;
  }

  public void setState(SemanticSearchState state) {
    this.state = state;
  }
}
