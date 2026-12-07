# view (Frameworks & Drivers)

Swing panels. A view reads from its `ViewModel`, listens for its changes, and
calls its `Controller` when the user acts. No business logic here.

`ViewManager` is the only class that changes what is on screen. It listens to
`ViewManagerModel` and shows the screen, tab or Research subtab the active view
names. To move to another view, a view calls its controller (e.g.
`LoginController.switchToSignupView()`); the presenter sets the active view.
Views never take navigation callbacks from `AppBuilder`.
