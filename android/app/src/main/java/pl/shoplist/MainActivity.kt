package pl.shoplist

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.shoplist.ui.lists.ShoppingListsScreen
import pl.shoplist.ui.lists.ShoppingListsViewModel
import pl.shoplist.ui.theme.ShopListTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as ShopListApp).container

        setContent {
            ShopListTheme {
                val listsViewModel: ShoppingListsViewModel = viewModel(
                    factory = ShoppingListsViewModel.Factory(
                        repository = container.shoppingRepository,
                        sessionPreferences = container.sessionPreferences
                    )
                )
                ShoppingListsScreen(viewModel = listsViewModel)
            }
        }
    }
}
