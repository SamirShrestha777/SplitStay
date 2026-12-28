package com.softwarica.splitstay.navigation

import android.app.Activity
import android.content.Context
import android.content.Intent
import com.softwarica.splitstay.MainActivity
import com.softwarica.splitstay.view.budget.BudgetFormActivity
import com.softwarica.splitstay.view.components.MainNavTab
import com.softwarica.splitstay.view.expense.AddExpenseActivity
import com.softwarica.splitstay.view.expense.DeleteExpenseActivity
import com.softwarica.splitstay.view.expense.EditExpenseActivity
import com.softwarica.splitstay.view.expense.ExpenseDetailActivity
import com.softwarica.splitstay.view.forgotpassword.ForgotPasswordActivity
import com.softwarica.splitstay.view.household.CreateHouseholdActivity
import com.softwarica.splitstay.view.household.EditHouseholdActivity
import com.softwarica.splitstay.view.household.HouseholdDetailsActivity
import com.softwarica.splitstay.view.household.HouseholdHostActivity
import com.softwarica.splitstay.view.login.LoginUIActivity
import com.softwarica.splitstay.view.login.WelcomeUIActivity
import com.softwarica.splitstay.view.register.RegisterUIActivity
import com.softwarica.splitstay.view.repayment.EditRepaymentActivity
import com.softwarica.splitstay.view.verifyemail.VerifyEmailActivity
import java.time.YearMonth

object AppNavigator {

    private fun navigateClearingStack(
        context: Context,
        destination: Class<*>
    ) {
        val intent = Intent(context, destination).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        context.startActivity(intent)
    }

    fun toWelcome(context: Context, finishCurrent: Boolean = false) {
        context.startActivity(
            Intent(context, WelcomeUIActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
            }
        )
        finishIfNeeded(context, finishCurrent)
    }

    fun toLogin(context: Context, finishCurrent: Boolean = false) {
        context.startActivity(Intent(context, LoginUIActivity::class.java))
        finishIfNeeded(context, finishCurrent)
    }

    fun toRegister(context: Context, finishCurrent: Boolean = false) {
        context.startActivity(Intent(context, RegisterUIActivity::class.java))
        finishIfNeeded(context, finishCurrent)
    }

    fun toCreateHousehold(context: Context) {
        navigateClearingStack(context, CreateHouseholdActivity::class.java)
    }

    fun toHome(context: Context) {
        navigateClearingStack(context, MainActivity::class.java)
    }

    private fun householdHostIntent(
        context: Context,
        householdId: String,
        initialTab: MainNavTab
    ): Intent = Intent(context, HouseholdHostActivity::class.java).apply {
        putExtra(HouseholdHostActivity.EXTRA_HOUSEHOLD_ID, householdId)
        putExtra(HouseholdHostActivity.EXTRA_INITIAL_TAB, initialTab.name)
    }

    fun toExpenseHistoryClearingStack(context: Context, householdId: String) {
        val intent = expenseHistoryIntent(context, householdId).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        context.startActivity(intent)
    }

    fun householdOverviewIntent(
        context: Context,
        householdId: String
    ): Intent = householdHostIntent(context, householdId, MainNavTab.OVERVIEW)

    fun toHouseholdOverviewClearingStack(context: Context, householdId: String) {
        val intent = householdOverviewIntent(context, householdId).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        context.startActivity(intent)
    }

    fun toHouseholdOverview(
        context: Context,
        householdId: String,
        finishCurrent: Boolean = false
    ) {
        context.startActivity(
            householdOverviewIntent(context, householdId).apply {
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
        )
        finishIfNeeded(context, finishCurrent)
    }

    fun toHouseholdDetails(
        context: Context,
        householdId: String,
        finishCurrent: Boolean = false
    ) {
        val intent = Intent(context, HouseholdDetailsActivity::class.java).apply {
            putExtra("HOUSEHOLD_ID", householdId)
        }
        context.startActivity(intent)
        finishIfNeeded(context, finishCurrent)
    }

    fun toEditHousehold(
        context: Context,
        householdId: String,
        finishCurrent: Boolean = false
    ) {
        val intent = Intent(context, EditHouseholdActivity::class.java).apply {
            putExtra("HOUSEHOLD_ID", householdId)
        }
        context.startActivity(intent)
        finishIfNeeded(context, finishCurrent)
    }

    fun addExpenseIntent(
        context: Context,
        householdId: String
    ): Intent = Intent(context, AddExpenseActivity::class.java).apply {
        putExtra("HOUSEHOLD_ID", householdId)
    }

    fun toAddExpense(
        context: Context,
        householdId: String,
        finishCurrent: Boolean = false
    ) {
        context.startActivity(addExpenseIntent(context, householdId))
        finishIfNeeded(context, finishCurrent)
    }

    fun editExpenseIntent(
        context: Context,
        householdId: String,
        expenseId: String
    ): Intent = Intent(context, EditExpenseActivity::class.java).apply {
        putExtra("HOUSEHOLD_ID", householdId)
        putExtra("EXPENSE_ID", expenseId)
    }

    fun toEditExpense(
        context: Context,
        householdId: String,
        expenseId: String,
        finishCurrent: Boolean = false
    ) {
        context.startActivity(editExpenseIntent(context, householdId, expenseId))
        finishIfNeeded(context, finishCurrent)
    }

    fun deleteExpenseIntent(
        context: Context,
        householdId: String,
        expenseId: String
    ): Intent = Intent(context, DeleteExpenseActivity::class.java).apply {
        putExtra("HOUSEHOLD_ID", householdId)
        putExtra("EXPENSE_ID", expenseId)
    }

    fun expenseDetailIntent(
        context: Context,
        householdId: String,
        expenseId: String
    ): Intent = Intent(context, ExpenseDetailActivity::class.java).apply {
        putExtra("HOUSEHOLD_ID", householdId)
        putExtra("EXPENSE_ID", expenseId)
    }

    fun toExpenseDetail(
        context: Context,
        householdId: String,
        expenseId: String,
        finishCurrent: Boolean = false
    ) {
        context.startActivity(expenseDetailIntent(context, householdId, expenseId))
        finishIfNeeded(context, finishCurrent)
    }

    fun expenseHistoryIntent(
        context: Context,
        householdId: String
    ): Intent = householdHostIntent(context, householdId, MainNavTab.EXPENSES)

    fun toExpenseHistory(
        context: Context,
        householdId: String,
        finishCurrent: Boolean = false
    ) {
        context.startActivity(
            expenseHistoryIntent(context, householdId).apply {
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
        )
        finishIfNeeded(context, finishCurrent)
    }

    fun repaymentHistoryIntent(
        context: Context,
        householdId: String
    ): Intent = householdHostIntent(context, householdId, MainNavTab.REPAYMENTS)

    fun toRepaymentHistory(
        context: Context,
        householdId: String,
        finishCurrent: Boolean = false
    ) {
        context.startActivity(
            repaymentHistoryIntent(context, householdId).apply {
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
        )
        finishIfNeeded(context, finishCurrent)
    }

    fun editRepaymentIntent(
        context: Context,
        householdId: String,
        repaymentId: String
    ): Intent = Intent(context, EditRepaymentActivity::class.java).apply {
        putExtra(EditRepaymentActivity.EXTRA_HOUSEHOLD_ID, householdId)
        putExtra(EditRepaymentActivity.EXTRA_REPAYMENT_ID, repaymentId)
    }

    fun budgetFormIntent(
        context: Context,
        householdId: String,
        month: YearMonth,
        amount: Double? = null
    ): Intent = Intent(context, BudgetFormActivity::class.java).apply {
        putExtra(BudgetFormActivity.EXTRA_HOUSEHOLD_ID, householdId)
        putExtra(BudgetFormActivity.EXTRA_MONTH, month.toString())
        amount?.let { putExtra(BudgetFormActivity.EXTRA_INITIAL_AMOUNT, it) }
    }

    fun toBudgetForm(
        context: Context,
        householdId: String,
        month: YearMonth,
        amount: Double? = null
    ) {
        context.startActivity(budgetFormIntent(context, householdId, month, amount))
    }

    fun toForgotPassword(context: Context) {
        context.startActivity(
            Intent(context, ForgotPasswordActivity::class.java)
        )
    }

    fun toVerifyEmail(
        context: Context,
        email: String,
        finishCurrent: Boolean = false
    ) {
        val intent = Intent(context, VerifyEmailActivity::class.java).apply {
            putExtra(VerifyEmailActivity.EXTRA_EMAIL, email)
        }
        context.startActivity(intent)
        finishIfNeeded(context, finishCurrent)
    }

    fun toWelcomeClearingStack(context: Context) {
        navigateClearingStack(context, WelcomeUIActivity::class.java)
    }

    fun toLoginClearingStack(context: Context) {
        navigateClearingStack(context, LoginUIActivity::class.java)
    }

    fun toRegisterClearingStack(context: Context) {
        navigateClearingStack(context, RegisterUIActivity::class.java)
    }

    fun back(activity: Activity) {
        if (activity.isTaskRoot) {
            toWelcome(activity, finishCurrent = true)
        } else {
            activity.finish()
        }
    }

    private fun finishIfNeeded(
        context: Context,
        finishCurrent: Boolean
    ) {
        if (finishCurrent && context is Activity) {
            context.finish()
        }
    }
}