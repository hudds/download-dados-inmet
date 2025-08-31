package dev.hudsonprojects.geodatainmet;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.concurrent.BlockingDeque;
import java.util.concurrent.LinkedBlockingDeque;

public class Main {

	
	private static final String PATH = "/home/hudson/Projetos/dados-estacoes-inmet/downloaded-data";
	private static final String TARGET_FILE = "/home/hudson/Projetos/dados-estacoes-inmet/downloaded-data/unified.csv";
	private static final String HEADER = "REGIAO;UF;ESTACAO;WMO;LATITUDE;LONGITUDE;ALTITUDE;DATA;HORA;PRECIPITACAO TOTAL, HORARIO (mm);PRESSAO ATMOSFERICA AO NIVEL DA ESTACAO, HORARIA (mB);PRESSAO ATMOSFERICA MAX.NA HORA ANT. (AUT) (mB);PRESSAO ATMOSFERICA MIN. NA HORA ANT. (AUT) (mB);RADIACAO GLOBAL (KJ/m2);TEMPERATURA DO AR - BULBO SECO, HORARIA (Celsius);TEMPERATURA DO PONTO DE ORVALHO (Celsius);TEMPERATURA MAXIMA NA HORA ANT. (AUT) (Celsius);TEMPERATURA MÍNIMA NA HORA ANT. (AUT) (Celsius);TEMPERATURA ORVALHO MAX. NA HORA ANT. (AUT) (Celsius);TEMPERATURA ORVALHO MIN. NA HORA ANT. (AUT) (Celsius);UMIDADE REL. MAX. NA HORA ANT. (AUT) (%);UMIDADE REL. MIN. NA HORA ANT. (AUT) (%);UMIDADE RELATIVA DO AR, HORARIA (%);VENTO, DIRECAO HORARIA (gr);VENTO, RAJADA MAXIMA (m/s);VENTO, VELOCIDADE HORARIA (m/s);"; 

	public static void main(String[] args) throws IOException {
		var basePath = new File(PATH);
		basePath.mkdirs();
		if (!basePath.exists()) {
			throw new IllegalArgumentException("Path " + PATH + " not found");
		}
		var targetFile = new File(TARGET_FILE);

		createFile(targetFile);

		var executionState = new ExecutionState();
		BlockingDeque<File> fileBuffer = new LinkedBlockingDeque<File>();
		var fileDownloader = FileDownloaderExecutor.builder()
				.setFirstYear(2006)
				.setLastYear(2025)
				.setExecutionState(executionState)
				.setFileBuffer(fileBuffer)
				.setPath(basePath)
				.setNumThreads(3)
				.build();
		fileDownloader.startDownload();
		
		BlockingDeque<String> lineBuffer = new LinkedBlockingDeque<String>();
		startListeningToFileBuffer(executionState, fileBuffer, lineBuffer);
		startReadingBuffer(targetFile, executionState, lineBuffer);
	}

	private static void startListeningToFileBuffer(ExecutionState executionState, BlockingDeque<File> fileBuffer, BlockingDeque<String> lineBuffer) {
		LineReader lineReader = LineReader.builder()
				.setExecutionState(executionState)
				.setOutputLineBuffer(lineBuffer)
				.setSourceFileBuffer(fileBuffer)
				.build();
		new Thread(lineReader::readLines).start();
	}

	

	private static void startReadingBuffer(File targetFile, ExecutionState executionState, BlockingDeque<String> lineBuffer) {
		var lineWriter = FileLineWriter.builder()
				.setExecutionState(executionState)
				.setHeader(HEADER)
				.setSourceBuffer(lineBuffer)
				.setTargetFile(targetFile)
				.build();
		new Thread(lineWriter::writeLines).start();
	}

	private static void createFile(File file) {
		if (!file.exists()) {
			file.getParentFile().mkdirs();
			try {
				file.createNewFile();
			} catch (IOException e) {
				throw new IllegalStateException("Failed to create new file: " + file, e);
			}

		}
		try (PrintWriter writer = new PrintWriter(file)) {
			writer.print("");
			writer.close();
		} catch (FileNotFoundException e) {
			throw new IllegalStateException("Failed to clear file: " + file, e);
		}
	}
}
