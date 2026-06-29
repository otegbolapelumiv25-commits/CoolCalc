package com.example.coolcalc

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class MainActivity : AppCompatActivity() {

    private lateinit var tvDisplay: TextView
    private lateinit var tvExpression: TextView

    private var currentInput = ""
    private var firstOperand = 0.0
    private var pendingOperator = ""
    private var justEvaluated = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.headerLayout)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(v.paddingLeft, systemBars.top, v.paddingRight, v.paddingBottom)
            insets
        }

        tvDisplay    = findViewById(R.id.tvDisplay)
        tvExpression = findViewById(R.id.tvExpression)

        val numIds = listOf(
            R.id.btn0, R.id.btn1, R.id.btn2, R.id.btn3,
            R.id.btn4, R.id.btn5, R.id.btn6, R.id.btn7,
            R.id.btn8, R.id.btn9
        )
        for (id in numIds) {
            val btn = findViewById<Button>(id)
            btn.setOnClickListener { onDigit(btn.text.toString()) }
        }

        findViewById<Button>(R.id.btnDot).setOnClickListener      { onDecimal() }
        findViewById<Button>(R.id.btnAdd).setOnClickListener      { onOperator("+") }
        findViewById<Button>(R.id.btnSubtract).setOnClickListener { onOperator("−") }
        findViewById<Button>(R.id.btnMultiply).setOnClickListener { onOperator("×") }
        findViewById<Button>(R.id.btnDivide).setOnClickListener   { onOperator("÷") }
        findViewById<Button>(R.id.btnEquals).setOnClickListener   { onEquals() }
        findViewById<Button>(R.id.btnClear).setOnClickListener    { onClear() }
        findViewById<Button>(R.id.btnDelete).setOnClickListener   { onDelete() }
        findViewById<Button>(R.id.btnSign).setOnClickListener     { onSign() }
        findViewById<Button>(R.id.btnPercent).setOnClickListener  { onPercent() }
        findViewById<Button>(R.id.btnScientific).setOnClickListener {
            val intent = Intent(this, ScientificActivity::class.java)
            startActivity(intent)
        }
    }

    private fun onDigit(digit: String) {
        if (justEvaluated) { currentInput = ""; justEvaluated = false }
        currentInput = if (currentInput == "0" && digit != ".") digit
        else currentInput + digit
        updateDisplay(currentInput)
    }

    private fun onDecimal() {
        if (justEvaluated) { currentInput = "0"; justEvaluated = false }
        if (currentInput.isEmpty()) currentInput = "0"
        if (!currentInput.contains(".")) currentInput += "."
        updateDisplay(currentInput)
    }

    private fun onOperator(op: String) {
        val inputToProcess = if (currentInput.isEmpty() && pendingOperator.isEmpty()) "0" else currentInput
        if (inputToProcess.isNotEmpty()) {
            if (pendingOperator.isNotEmpty() && !justEvaluated) {
                val result = evaluate(firstOperand, safeDouble(inputToProcess), pendingOperator)
                firstOperand = result
                tvExpression.text = "${formatNumber(result)} $op"
            } else {
                firstOperand = safeDouble(inputToProcess)
                tvExpression.text = "${formatNumber(firstOperand)} $op"
            }
            currentInput    = ""
            pendingOperator = op
            justEvaluated   = false
        } else if (pendingOperator.isNotEmpty()) {
            pendingOperator = op
            val expr = tvExpression.text.toString()
            if (expr.length > 2)
                tvExpression.text = "${expr.dropLast(2)} $op"
        }
    }

    private fun onEquals() {
        if (pendingOperator.isEmpty() || currentInput.isEmpty()) return
        val second = safeDouble(currentInput)
        val result = evaluate(firstOperand, second, pendingOperator)
        tvExpression.text =
            "${formatNumber(firstOperand)} $pendingOperator ${formatNumber(second)} ="
        updateDisplay(formatNumber(result))
        firstOperand    = result
        currentInput    = formatNumber(result)
        pendingOperator = ""
        justEvaluated   = true
    }

    private fun onClear() {
        currentInput    = ""
        firstOperand    = 0.0
        pendingOperator = ""
        justEvaluated   = false
        tvDisplay.text    = "0"
        tvExpression.text = ""
    }

    private fun onDelete() {
        if (currentInput.isNotEmpty() && !justEvaluated) {
            currentInput = currentInput.dropLast(1)
            updateDisplay(currentInput)
        }
    }

    private fun onSign() {
        if (currentInput.isEmpty() || currentInput == "0") return
        currentInput = if (currentInput.startsWith("-")) currentInput.substring(1)
        else "-$currentInput"
        updateDisplay(currentInput)
    }

    private fun onPercent() {
        if (currentInput.isEmpty()) return
        currentInput = formatNumber(safeDouble(currentInput) / 100.0)
        updateDisplay(currentInput)
    }

    private fun evaluate(a: Double, b: Double, op: String): Double = when (op) {
        "+"  -> a + b
        "−"  -> a - b
        "×"  -> a * b
        "÷"  -> if (b == 0.0) Double.NaN else a / b
        else -> b
    }

    private fun safeDouble(s: String): Double = s.toDoubleOrNull() ?: 0.0

    private fun formatNumber(value: Double): String {
        if (value.isNaN() || value.isInfinite()) return "Error"
        if (value == kotlin.math.floor(value) && kotlin.math.abs(value) < 1e15)
            return value.toLong().toString()
        
        val s = "%.10g".format(java.util.Locale.US, value)
        return if (s.contains(".") && !s.contains("e", ignoreCase = true)) {
            s.trimEnd('0').trimEnd('.')
        } else if (s.contains("e", ignoreCase = true)) {
            val parts = s.split(Regex("[eE]"))
            val mantissa = parts[0].trimEnd('0').trimEnd('.')
            mantissa + "e" + parts[1]
        } else {
            s
        }
    }

    private fun updateDisplay(text: String) {
        tvDisplay.text = text.ifEmpty { "0" }
    }
}