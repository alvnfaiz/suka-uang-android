import 'package:flutter_test/flutter_test.dart';
import 'package:sukauang/main.dart';

void main() {
  testWidgets('Shows the Suka Uang iOS placeholder', (tester) async {
    await tester.pumpWidget(const SukaUangApp());
    expect(find.text('Suka Uang'), findsOneWidget);
    expect(find.text('Versi iOS sedang dikembangkan.'), findsOneWidget);
  });
}
