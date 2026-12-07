# interface_adapter (Interface Adapters)

One sub-package per use case, e.g. `interface_adapter/search_stock/`, containing
the `Controller`, `Presenter` and `ViewModel` for that use case. A simple view model
holds every field its view displays itself. A view with several parts, or one that keeps
what the user typed, uses an `XState` class in the same package instead, which the view
model stores and fires (e.g. `strategies/StrategiesState`).
Shared view-switching code (e.g. `ViewManagerModel`) lives at the top level.
Presenters are the only classes that set `ViewManagerModel`'s active view, then
fire it; `view/ViewManager` listens and shows that view.

May import from `use_case` and `entity`, never from `view` or `data_access`.
